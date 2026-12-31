package com.example.position.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 设备导入失败明细
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DeviceImportFailVO {

    /** Excel 行号（与 Excel 中显示的行号一致，表头为第 1 行） */
    private Integer rowNum;

    /** 该行填写的设备编号（可能为空） */
    private String deviceNo;

    /** 导入失败原因 */
    private String reason;
}
