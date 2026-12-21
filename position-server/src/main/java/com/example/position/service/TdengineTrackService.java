package com.example.position.service;

import com.example.position.common.BusinessException;
import com.example.position.entity.Device;
import com.example.position.entity.DeviceReport;
import com.example.position.vo.DeviceTrackPointVO;
import com.example.position.config.TdengineProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.regex.Pattern;

/**
 * TDengine 轨迹读写服务。
 * <p>
 * 每台设备对应超级表 device_track 下的子表 t_device_{deviceId}，首次写入时自动建库、建超级表。
 * 写入以 MySQL 为主链路，TDengine 写入失败只记录日志，不影响上报结果。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TdengineTrackService {

    private static final Pattern IDENTIFIER = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    /** 单次轨迹查询最大返回点数，避免一次拉取过多数据拖垮服务与地图 */
    public static final int MAX_TRACK_POINTS = 20000;

    private final TdengineProperties properties;

    /** 库/超级表是否已初始化 */
    private volatile boolean schemaReady = false;

    /**
     * 追加一条轨迹点（best-effort，异常在内部消化）
     */
    public void appendPoint(Device device, DeviceReport report) {
        if (device == null || device.getId() == null
                || report == null || report.getReportTime() == null) {
            return;
        }
        try {
            ensureSchema();
            String db = database();
            String table = childTable(device.getId());
            long tsMillis = report.getReportTime().atZone(BUSINESS_ZONE).toInstant().toEpochMilli();
            long userId = device.getOwnerId() == null ? 0L : device.getOwnerId();

            // 子表不存在时由 USING ... TAGS 自动创建
            String sql = "INSERT INTO `" + db + "`.`" + table + "`"
                    + " USING `" + db + "`.`device_track` TAGS (" + literal(device.getDeviceNo()) + ", " + userId + ")"
                    + " VALUES (" + tsMillis + ", "
                    + num(report.getLng()) + ", "
                    + num(report.getLat()) + ", "
                    + num(report.getSpeed()) + ", "
                    + (report.getDirection() == null ? "NULL" : report.getDirection()) + ", "
                    + num(report.getAltitude()) + ", "
                    + num(report.getAccuracy()) + ", "
                    + (report.getBattery() == null ? "NULL" : report.getBattery()) + ")";
            execute(properties.getUrl(), sql);
            log.debug("TDengine 轨迹写入成功 deviceId={}, deviceNo={}, ts={}",
                    device.getId(), device.getDeviceNo(), report.getReportTime());
        } catch (Exception e) {
            log.error("写入 TDengine 轨迹失败 deviceId={}, deviceNo={}, reportTime={}: {}",
                    device.getId(), device.getDeviceNo(), report.getReportTime(), e.getMessage());
        }
    }

    /**
     * 查询某设备在时间范围内的轨迹点（按时间升序）。
     * 设备未上报过则返回空列表；超过最大点数限制时抛出业务异常提示缩短时间范围。
     */
    public List<DeviceTrackPointVO> queryTrack(Long deviceId, LocalDateTime startTime, LocalDateTime endTime) {
        try {
            ensureSchema();
            String db = database();
            String table = childTable(deviceId);
            if (!tableExists(db, table)) {
                return List.of();
            }

            long startMs = startTime.atZone(BUSINESS_ZONE).toInstant().toEpochMilli();
            long endMs = endTime.atZone(BUSINESS_ZONE).toInstant().toEpochMilli();
            String sql = "SELECT ts, lng, lat, speed, direction, altitude, accuracy, battery FROM `"
                    + db + "`.`" + table + "` WHERE ts >= " + startMs + " AND ts <= " + endMs
                    + " ORDER BY ts ASC LIMIT " + (MAX_TRACK_POINTS + 1);

            List<DeviceTrackPointVO> points = new ArrayList<>();
            try (Connection conn = openConnection(properties.getUrl());
                 Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(sql)) {
                while (rs.next()) {
                    if (points.size() >= MAX_TRACK_POINTS) {
                        throw new BusinessException("该时间段内轨迹点超过 " + MAX_TRACK_POINTS
                                + " 个，请缩短查询时间范围");
                    }
                    DeviceTrackPointVO point = new DeviceTrackPointVO();
                    point.setTs(rs.getTimestamp("ts") == null ? null : rs.getTimestamp("ts").toLocalDateTime());
                    point.setLng(rs.getBigDecimal("lng"));
                    point.setLat(rs.getBigDecimal("lat"));
                    point.setSpeed(rs.getBigDecimal("speed"));
                    int direction = rs.getInt("direction");
                    point.setDirection(rs.wasNull() ? null : direction);
                    point.setAltitude(rs.getBigDecimal("altitude"));
                    point.setAccuracy(rs.getBigDecimal("accuracy"));
                    int battery = rs.getInt("battery");
                    point.setBattery(rs.wasNull() ? null : battery);
                    points.add(point);
                }
            }
            return points;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("查询 TDengine 轨迹失败 deviceId={}, startTime={}, endTime={}: {}",
                    deviceId, startTime, endTime, e.getMessage());
            throw new BusinessException("查询轨迹失败：" + e.getMessage());
        }
    }

    private boolean tableExists(String db, String table) throws Exception {
        String sql = "SELECT COUNT(*) FROM information_schema.ins_tables WHERE db_name = "
                + literal(db) + " AND table_name = " + literal(table);
        try (Connection conn = openConnection(properties.getUrl());
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            return rs.next() && rs.getLong(1) > 0;
        }
    }

    private void ensureSchema() throws Exception {
        if (schemaReady) {
            return;
        }
        synchronized (this) {
            if (schemaReady) {
                return;
            }
            String db = database();
            int keepDays = Math.max(properties.getKeepDays(), 1);
            // 建库前数据库尚不存在，连接 URL 不能指定库名，否则驱动会先执行 USE 报错
            execute(serverUrl(), "CREATE DATABASE IF NOT EXISTS `" + db + "`"
                    + " KEEP " + keepDays + " DURATION 1d VGROUPS 2 PRECISION 'ms'");
            execute(properties.getUrl(), "CREATE STABLE IF NOT EXISTS `" + db + "`.`device_track` ("
                    + "`ts` TIMESTAMP, "
                    + "`lng` DOUBLE, "
                    + "`lat` DOUBLE, "
                    + "`speed` DOUBLE, "
                    + "`direction` SMALLINT, "
                    + "`altitude` DOUBLE, "
                    + "`accuracy` DOUBLE, "
                    + "`battery` INT"
                    + ") TAGS (`device_no` VARCHAR(64), `user_id` BIGINT)");
            schemaReady = true;
            log.info("TDengine 轨迹库结构已就绪 database={}, keepDays={}", db, keepDays);
        }
    }

    private void execute(String url, String sql) throws Exception {
        try (Connection conn = openConnection(url);
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        }
    }

    private Connection openConnection(String url) throws Exception {
        Class.forName(properties.getDriverClassName());
        Properties info = new Properties();
        if (StringUtils.hasText(properties.getUsername())) {
            info.setProperty("user", properties.getUsername());
        }
        if (StringUtils.hasText(properties.getPassword())) {
            info.setProperty("password", properties.getPassword());
        }
        return DriverManager.getConnection(url, info);
    }

    /** 去掉 URL 路径中的数据库名，用于建库等尚未选择数据库的语句 */
    private String serverUrl() {
        String url = properties.getUrl();
        int schemeEnd = url.indexOf("://");
        if (schemeEnd < 0) {
            return url;
        }
        int pathStart = url.indexOf('/', schemeEnd + 3);
        if (pathStart < 0) {
            return url;
        }
        int queryStart = url.indexOf('?', pathStart);
        String path = queryStart < 0 ? url.substring(pathStart) : url.substring(pathStart, queryStart);
        String dbPath = "/" + database();
        if (!dbPath.equals(path) && !(dbPath + "/").equals(path)) {
            return url;
        }
        return url.substring(0, pathStart) + (queryStart < 0 ? "" : url.substring(queryStart));
    }

    private String database() {
        String db = properties.getDatabase();
        if (!StringUtils.hasText(db) || !IDENTIFIER.matcher(db).matches()) {
            throw new IllegalArgumentException("非法 TDengine 数据库名: " + db);
        }
        return db;
    }

    private String childTable(Long deviceId) {
        return "t_device_" + deviceId;
    }

    /** 字符串字面量，转义反斜杠与单引号 */
    private String literal(String value) {
        if (value == null) {
            return "NULL";
        }
        return "'" + value.replace("\\", "\\\\").replace("'", "''") + "'";
    }

    private String num(BigDecimal value) {
        return value == null ? "NULL" : value.toPlainString();
    }
}
