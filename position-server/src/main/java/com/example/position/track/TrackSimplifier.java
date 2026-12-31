package com.example.position.track;

import com.example.position.vo.DeviceTrackPointVO;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;

/**
 * 轨迹去噪与抽稀算法。
 * <p>
 * 纯静态实现，不依赖 Spring 与任何业务代码，可独立单元测试。
 */
public final class TrackSimplifier {

    private TrackSimplifier() {
    }

    private static final double EARTH_RADIUS_METERS = 6371000d;
    /** 每度纬度对应的米数 */
    private static final double METERS_PER_DEGREE_LAT = 110540d;
    /** 每度经度对应的米数（赤道），实际使用需乘以纬度余弦 */
    private static final double METERS_PER_DEGREE_LNG = 111320d;

    /**
     * 去噪：过滤无效坐标、低精度点、GPS 漂移点、重复点，并压缩静止驻留点簇。
     * 首末点始终保留，保证轨迹起终点稳定。
     */
    public static List<DeviceTrackPointVO> denoise(List<DeviceTrackPointVO> points, TrackSimplifyOptions options) {
        List<DeviceTrackPointVO> sorted = sortByTime(points);
        int size = sorted.size();
        if (size < 3) {
            return sorted;
        }

        List<DeviceTrackPointVO> valid = filterInvalid(sorted, options);
        if (valid.size() < 3) {
            return valid;
        }

        List<DeviceTrackPointVO> stable = removeJumpAndDuplicate(valid, options);
        return compressStationary(stable, options);
    }

    /**
     * 抽稀：Douglas-Peucker 垂距法，保留首末点并用显式栈迭代展开，避免深递归。
     * 点数不超过 minPoints 时原样返回。
     */
    public static List<DeviceTrackPointVO> simplify(List<DeviceTrackPointVO> points, TrackSimplifyOptions options) {
        int size = points.size();
        double tolerance = options.getToleranceMeters();
        if (size < 3 || size <= options.getMinPoints() || tolerance <= 0) {
            return points;
        }
        // 端点坐标缺失时无法投影，直接放弃抽稀，避免轨迹被压成两点
        if (!hasCoordinate(points.get(0)) || !hasCoordinate(points.get(size - 1))) {
            return points;
        }

        // 局部等距投影：经纬度换算成米制平面坐标，避免逐点球面计算
        double originLat = toDouble(points.get(0).getLat());
        double originLng = toDouble(points.get(0).getLng());
        double cosLat = Math.cos(Math.toRadians(originLat));
        double[] xs = new double[size];
        double[] ys = new double[size];
        for (int i = 0; i < size; i++) {
            xs[i] = (toDouble(points.get(i).getLng()) - originLng) * METERS_PER_DEGREE_LNG * cosLat;
            ys[i] = (toDouble(points.get(i).getLat()) - originLat) * METERS_PER_DEGREE_LAT;
        }

        boolean[] keep = new boolean[size];
        keep[0] = true;
        keep[size - 1] = true;
        Deque<int[]> stack = new ArrayDeque<>();
        stack.push(new int[]{0, size - 1});
        while (!stack.isEmpty()) {
            int[] range = stack.pop();
            int start = range[0];
            int end = range[1];
            if (end - start < 2) {
                continue;
            }
            double maxDistance = -1d;
            int maxIndex = -1;
            for (int i = start + 1; i < end; i++) {
                double distance = pointToSegmentDistance(xs[i], ys[i], xs[start], ys[start], xs[end], ys[end]);
                if (distance > maxDistance) {
                    maxDistance = distance;
                    maxIndex = i;
                }
            }
            if (maxIndex > 0 && maxDistance > tolerance) {
                keep[maxIndex] = true;
                stack.push(new int[]{start, maxIndex});
                stack.push(new int[]{maxIndex, end});
            }
        }

        List<DeviceTrackPointVO> result = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            if (keep[i]) {
                result.add(points.get(i));
            }
        }
        return result.size() >= 2 ? result : points;
    }

    /** 两点间球面距离（米） */
    public static double distanceMeters(DeviceTrackPointVO a, DeviceTrackPointVO b) {
        double lat1 = Math.toRadians(toDouble(a.getLat()));
        double lat2 = Math.toRadians(toDouble(b.getLat()));
        double deltaLat = lat2 - lat1;
        double deltaLng = Math.toRadians(toDouble(b.getLng()) - toDouble(a.getLng()));
        double sinLat = Math.sin(deltaLat / 2);
        double sinLng = Math.sin(deltaLng / 2);
        double h = sinLat * sinLat + Math.cos(lat1) * Math.cos(lat2) * sinLng * sinLng;
        return 2 * EARTH_RADIUS_METERS * Math.asin(Math.min(1d, Math.sqrt(h)));
    }

    /** 过滤无坐标点与定位精度过差的点，首末点豁免 */
    private static List<DeviceTrackPointVO> filterInvalid(List<DeviceTrackPointVO> sorted,
                                                          TrackSimplifyOptions options) {
        int size = sorted.size();
        List<DeviceTrackPointVO> result = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            DeviceTrackPointVO point = sorted.get(i);
            boolean edge = i == 0 || i == size - 1;
            if (!hasCoordinate(point)) {
                if (edge) {
                    result.add(point);
                }
                continue;
            }
            if (!edge && isPoorAccuracy(point, options)) {
                continue;
            }
            result.add(point);
        }
        return result;
    }

    /** 相对上一个保留点比较，剔除 GPS 漂移点与重复上报点，末点强制保留 */
    private static List<DeviceTrackPointVO> removeJumpAndDuplicate(List<DeviceTrackPointVO> points,
                                                                  TrackSimplifyOptions options) {
        List<DeviceTrackPointVO> result = new ArrayList<>(points.size());
        for (DeviceTrackPointVO point : points) {
            if (result.isEmpty()) {
                result.add(point);
                continue;
            }
            DeviceTrackPointVO previous = result.get(result.size() - 1);
            if (!hasCoordinate(previous) || !hasCoordinate(point)) {
                result.add(point);
                continue;
            }
            if (isDuplicate(previous, point, options) || isJump(previous, point, options)) {
                continue;
            }
            result.add(point);
        }
        DeviceTrackPointVO last = points.get(points.size() - 1);
        if (result.get(result.size() - 1) != last) {
            result.add(last);
        }
        return result;
    }

    /** 连续静止点簇只保留簇首与簇尾，避免长时间停车时轨迹被涂成一团 */
    private static List<DeviceTrackPointVO> compressStationary(List<DeviceTrackPointVO> points,
                                                               TrackSimplifyOptions options) {
        int size = points.size();
        List<DeviceTrackPointVO> result = new ArrayList<>(size);
        int index = 0;
        while (index < size) {
            DeviceTrackPointVO head = points.get(index);
            result.add(head);
            int next = index + 1;
            while (next < size
                    && isStationary(points.get(next), options)
                    && hasCoordinate(head) && hasCoordinate(points.get(next))
                    && distanceMeters(head, points.get(next)) < options.getStationaryRadiusMeters()) {
                next++;
            }
            if (next - index > 2) {
                result.add(points.get(next - 1));
            } else {
                for (int i = index + 1; i < next; i++) {
                    result.add(points.get(i));
                }
            }
            index = next;
        }
        return result;
    }

    private static boolean isPoorAccuracy(DeviceTrackPointVO point, TrackSimplifyOptions options) {
        return point.getAccuracy() != null
                && point.getAccuracy().doubleValue() > options.getMaxAccuracyMeters();
    }

    private static boolean isStationary(DeviceTrackPointVO point, TrackSimplifyOptions options) {
        return point.getSpeed() != null
                && point.getSpeed().doubleValue() < options.getStationarySpeedKmh();
    }

    private static boolean isDuplicate(DeviceTrackPointVO previous, DeviceTrackPointVO current,
                                       TrackSimplifyOptions options) {
        long seconds = secondsBetween(previous, current);
        if (seconds < 0 || seconds > options.getDuplicateSeconds()) {
            return false;
        }
        return distanceMeters(previous, current) < options.getDuplicateDistanceMeters();
    }

    private static boolean isJump(DeviceTrackPointVO previous, DeviceTrackPointVO current,
                                  TrackSimplifyOptions options) {
        long seconds = secondsBetween(previous, current);
        if (seconds <= 0) {
            return false;
        }
        double distance = distanceMeters(previous, current);
        if (distance < options.getMaxJumpDistanceMeters()) {
            return false;
        }
        double speedKmh = distance / seconds * 3.6d;
        return speedKmh > options.getMaxJumpSpeedKmh();
    }

    /** 相邻两点时间差（秒），时间缺失返回 -1 */
    private static long secondsBetween(DeviceTrackPointVO previous, DeviceTrackPointVO current) {
        if (previous.getTs() == null || current.getTs() == null) {
            return -1L;
        }
        return Duration.between(previous.getTs(), current.getTs()).getSeconds();
    }

    private static List<DeviceTrackPointVO> sortByTime(List<DeviceTrackPointVO> points) {
        List<DeviceTrackPointVO> sorted = new ArrayList<>(points);
        sorted.sort(Comparator.comparing(DeviceTrackPointVO::getTs,
                Comparator.nullsLast(Comparator.naturalOrder())));
        return sorted;
    }

    private static boolean hasCoordinate(DeviceTrackPointVO point) {
        return point != null && point.getLng() != null && point.getLat() != null;
    }

    /** 点到线段的距离（米），线段退化为点时按点距计算 */
    private static double pointToSegmentDistance(double px, double py, double x1, double y1,
                                                 double x2, double y2) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double lengthSquared = dx * dx + dy * dy;
        if (lengthSquared == 0) {
            return Math.hypot(px - x1, py - y1);
        }
        double ratio = ((px - x1) * dx + (py - y1) * dy) / lengthSquared;
        ratio = Math.max(0, Math.min(1, ratio));
        double projX = x1 + ratio * dx;
        double projY = y1 + ratio * dy;
        return Math.hypot(px - projX, py - projY);
    }

    private static double toDouble(BigDecimal value) {
        return value == null ? Double.NaN : value.doubleValue();
    }
}
