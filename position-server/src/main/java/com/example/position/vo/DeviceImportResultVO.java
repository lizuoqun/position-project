package com.example.position.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 设备 Excel 导入结果
 */
@Data
public class DeviceImportResultVO {

    /** 本次解析到的数据行数（不含空行） */
    private int totalRows;

    /** 入库成功条数 */
    private int successCount;

    /** 入库失败条数 */
    private int failCount;

    /** 失败行明细（行号、设备编号、失败原因） */
    private List<DeviceImportFailVO> failures = new ArrayList<>();
}
