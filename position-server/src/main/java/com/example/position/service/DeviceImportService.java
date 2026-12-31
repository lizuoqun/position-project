package com.example.position.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.position.common.BusinessException;
import com.example.position.dto.DeviceSaveRequest;
import com.example.position.entity.DeviceGroup;
import com.example.position.mapper.DeviceGroupMapper;
import com.example.position.security.DataScope;
import com.example.position.vo.DeviceImportFailVO;
import com.example.position.vo.DeviceImportResultVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 设备 Excel 导入服务：逐行解析校验并入库，返回成功/失败条数与失败原因
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DeviceImportService {

    /** 单次导入的最大数据行数 */
    private static final int MAX_IMPORT_ROWS = 1000;

    private static final Pattern DEVICE_NO_PATTERN = Pattern.compile("^[A-Za-z0-9_-]+$");
    private static final Pattern IMEI_PATTERN = Pattern.compile("^[A-Za-z0-9]*$");

    private final DeviceService deviceService;
    private final DeviceGroupMapper groupMapper;

    /** 解析 Excel 并逐行导入设备，单行失败不影响其他行 */
    public DeviceImportResultVO importDevices(MultipartFile file, DataScope scope) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择要导入的 Excel 文件");
        }
        String filename = file.getOriginalFilename();
        String lowerName = filename == null ? "" : filename.toLowerCase(Locale.ROOT);
        if (!lowerName.endsWith(".xlsx") && !lowerName.endsWith(".xls")) {
            throw new BusinessException("仅支持 .xlsx 或 .xls 格式的 Excel 文件");
        }

        try (InputStream inputStream = file.getInputStream();
             Workbook workbook = WorkbookFactory.create(inputStream)) {
            if (workbook.getNumberOfSheets() == 0) {
                throw new BusinessException("Excel 中没有可读取的工作表");
            }
            Sheet sheet = workbook.getSheetAt(0);
            Row headerRow = sheet.getRow(sheet.getFirstRowNum());
            Map<String, Integer> headers = readHeader(headerRow);
            if (!headers.containsKey(normalizeHeader("设备编号"))) {
                throw new BusinessException("Excel 模板不正确：缺少「设备编号」列，请下载样例模板");
            }
            ColumnMapping columns = buildColumnMapping(headers);

            List<Row> dataRows = new ArrayList<>();
            for (int i = sheet.getFirstRowNum() + 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null || isEmptyRow(row, columns)) {
                    continue;
                }
                dataRows.add(row);
            }
            if (dataRows.isEmpty()) {
                throw new BusinessException("Excel 中没有可导入的数据行");
            }
            if (dataRows.size() > MAX_IMPORT_ROWS) {
                throw new BusinessException("单次最多导入 " + MAX_IMPORT_ROWS + " 行数据，请拆分文件后重试");
            }

            return doImport(dataRows, columns, scope);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.warn("设备导入解析失败 fileName={}: {}", filename, e.getMessage(), e);
            throw new BusinessException("Excel 文件解析失败，请确认文件格式是否正确");
        }
    }

    // ------------------------------------------------------------------
    // 内部方法
    // ------------------------------------------------------------------

    private DeviceImportResultVO doImport(List<Row> dataRows, ColumnMapping columns, DataScope scope) {
        DeviceImportResultVO result = new DeviceImportResultVO();
        Map<String, Long> groupIds = loadGroupIds();
        Set<String> fileDeviceNos = new HashSet<>();
        Set<String> fileImeis = new HashSet<>();

        for (Row row : dataRows) {
            int rowNum = row.getRowNum() + 1;
            String deviceNo = cellText(row, columns.deviceNo());
            result.setTotalRows(result.getTotalRows() + 1);
            try {
                DeviceSaveRequest request = buildRowRequest(row, columns, scope, groupIds,
                        fileDeviceNos, fileImeis);
                deviceService.saveDevice(request, scope);
                result.setSuccessCount(result.getSuccessCount() + 1);
            } catch (BusinessException e) {
                result.getFailures().add(new DeviceImportFailVO(rowNum, deviceNo, e.getMessage()));
            } catch (Exception e) {
                log.warn("设备导入第 {} 行保存失败 deviceNo={}: {}", rowNum, deviceNo, e.getMessage(), e);
                result.getFailures().add(new DeviceImportFailVO(rowNum, deviceNo, "保存失败，请检查数据后重试"));
            }
        }
        result.setFailCount(result.getFailures().size());
        return result;
    }

    /** 解析并校验单行数据，校验不通过抛出业务异常（异常信息即失败原因） */
    private DeviceSaveRequest buildRowRequest(Row row, ColumnMapping columns, DataScope scope,
                                              Map<String, Long> groupIds,
                                              Set<String> fileDeviceNos, Set<String> fileImeis) {
        String deviceNo = cellText(row, columns.deviceNo());
        if (!StringUtils.hasText(deviceNo)) {
            throw new BusinessException("设备编号不能为空");
        }
        if (deviceNo.length() > 64) {
            throw new BusinessException("设备编号最多64字符");
        }
        if (!DEVICE_NO_PATTERN.matcher(deviceNo).matches()) {
            throw new BusinessException("设备编号只能包含字母、数字、下划线、连字符");
        }
        if (!fileDeviceNos.add(deviceNo)) {
            throw new BusinessException("设备编号在文件中重复");
        }

        String deviceName = cellText(row, columns.deviceName());
        if (deviceName != null && deviceName.length() > 128) {
            throw new BusinessException("设备名称最多128字符");
        }
        String model = cellText(row, columns.model());
        if (model != null && model.length() > 64) {
            throw new BusinessException("设备型号最多64字符");
        }
        String firmwareVersion = cellText(row, columns.firmwareVersion());
        if (firmwareVersion != null && firmwareVersion.length() > 32) {
            throw new BusinessException("固件版本最多32字符");
        }
        String imei = cellText(row, columns.imei());
        if (imei != null) {
            if (imei.length() > 32) {
                throw new BusinessException("IMEI 最多32字符");
            }
            if (!IMEI_PATTERN.matcher(imei).matches()) {
                throw new BusinessException("IMEI 只能包含字母、数字");
            }
            if (!fileImeis.add(imei)) {
                throw new BusinessException("IMEI 在文件中重复");
            }
        }
        String simNo = cellText(row, columns.simNo());
        if (simNo != null && simNo.length() > 32) {
            throw new BusinessException("SIM卡号最多32字符");
        }

        Long groupId = null;
        String groupName = cellText(row, columns.groupName());
        if (groupName != null) {
            groupId = groupIds.get(groupName);
            if (groupId == null) {
                throw new BusinessException("所属分组不存在：" + groupName);
            }
        }

        // 导入设备的所属用户统一为当前登录用户，不允许通过 Excel 指定
        Long ownerId = scope == null ? null : scope.userId();

        DeviceSaveRequest request = new DeviceSaveRequest();
        request.setDeviceNo(deviceNo);
        request.setDeviceName(deviceName);
        request.setModel(model);
        request.setFirmwareVersion(firmwareVersion);
        request.setImei(imei);
        request.setSimNo(simNo);
        request.setGroupId(groupId);
        request.setOwnerId(ownerId);
        request.setStatus(parseStatus(cellText(row, columns.status())));
        return request;
    }

    private Integer parseStatus(String text) {
        if (text == null) {
            return 0;
        }
        return switch (text) {
            case "0", "离线" -> 0;
            case "1", "在线" -> 1;
            case "2", "故障" -> 2;
            case "3", "停用" -> 3;
            default -> throw new BusinessException("设备状态不合法，仅支持 离线/在线/故障/停用 或 0/1/2/3");
        };
    }

    private Map<String, Long> loadGroupIds() {
        Map<String, Long> groupIds = new HashMap<>();
        groupMapper.selectList(new LambdaQueryWrapper<DeviceGroup>()
                        .select(DeviceGroup::getId, DeviceGroup::getGroupName))
                .forEach(group -> groupIds.putIfAbsent(group.getGroupName(), group.getId()));
        return groupIds;
    }

    private record ColumnMapping(int deviceNo, int deviceName, int model, int firmwareVersion,
                                 int imei, int simNo, int groupName, int status) {
    }

    private ColumnMapping buildColumnMapping(Map<String, Integer> headers) {
        return new ColumnMapping(
                findColumn(headers, "设备编号", "deviceNo"),
                findColumn(headers, "设备名称", "deviceName"),
                findColumn(headers, "设备型号", "型号", "model"),
                findColumn(headers, "固件版本", "firmwareVersion"),
                findColumn(headers, "IMEI"),
                findColumn(headers, "SIM卡号", "SIM"),
                findColumn(headers, "所属分组", "分组"),
                findColumn(headers, "状态", "设备状态")
        );
    }

    private Map<String, Integer> readHeader(Row headerRow) {
        Map<String, Integer> headers = new HashMap<>();
        if (headerRow == null) {
            return headers;
        }
        DataFormatter formatter = new DataFormatter();
        for (Cell cell : headerRow) {
            String text = normalizeHeader(formatter.formatCellValue(cell));
            if (text != null) {
                headers.putIfAbsent(text, cell.getColumnIndex());
            }
        }
        return headers;
    }

    private int findColumn(Map<String, Integer> headers, String... aliases) {
        for (String alias : aliases) {
            Integer index = headers.get(normalizeHeader(alias));
            if (index != null) {
                return index;
            }
        }
        return -1;
    }

    /** 表头归一化：去除空白与 * 标记并统一大写，便于容错匹配 */
    private String normalizeHeader(String text) {
        if (!StringUtils.hasText(text)) {
            return null;
        }
        String normalized = text.replace("*", "").replace("＊", "").replaceAll("\\s+", "").trim();
        return normalized.isEmpty() ? null : normalized.toUpperCase(Locale.ROOT);
    }

    private boolean isEmptyRow(Row row, ColumnMapping columns) {
        int[] indexes = {columns.deviceNo(), columns.deviceName(), columns.model(), columns.firmwareVersion(),
                columns.imei(), columns.simNo(), columns.groupName(), columns.status()};
        for (int index : indexes) {
            if (cellText(row, index) != null) {
                return false;
            }
        }
        return true;
    }

    private String cellText(Row row, int columnIndex) {
        if (row == null || columnIndex < 0) {
            return null;
        }
        Cell cell = row.getCell(columnIndex, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
        if (cell == null) {
            return null;
        }
        CellType type = cell.getCellType() == CellType.FORMULA
                ? cell.getCachedFormulaResultType() : cell.getCellType();
        String text = switch (type) {
            case STRING -> cell.getStringCellValue();
            // 数值单元格（如长数字编号）按原值输出，避免出现科学计数法
            case NUMERIC -> BigDecimal.valueOf(cell.getNumericCellValue()).stripTrailingZeros().toPlainString();
            case BOOLEAN -> Boolean.toString(cell.getBooleanCellValue());
            default -> null;
        };
        if (text == null) {
            return null;
        }
        String trimmed = text.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
