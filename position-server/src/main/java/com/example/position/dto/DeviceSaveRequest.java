package com.example.position.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 设备新增/修改请求
 */
@Data
public class DeviceSaveRequest {

    /** 修改时传入的设备 ID */
    private Long id;

    @NotBlank(message = "设备编号不能为空")
    @Size(max = 64, message = "设备编号最多64字符")
    @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "设备编号只能包含字母、数字、下划线、连字符")
    private String deviceNo;

    @Size(max = 128, message = "设备名称最多128字符")
    private String deviceName;

    @Size(max = 32, message = "IMEI 最多32字符")
    @Pattern(regexp = "^[A-Za-z0-9]*$", message = "IMEI 只能包含字母、数字")
    private String imei;

    @Size(max = 64, message = "设备型号最多64字符")
    private String model;

    @Size(max = 32, message = "SIM卡号最多32字符")
    private String simNo;

    @Size(max = 32, message = "固件版本最多32字符")
    private String firmwareVersion;

    /** MQTT 上报鉴权令牌：新增留空自动生成；修改留空表示不修改 */
    @Size(max = 255, message = "MQTT令牌最多255字符")
    private String mqttToken;

    /** 所属用户ID */
    private Long ownerId;

    /** 分组ID */
    private Long groupId;

    /** 状态: 0离线 1在线 2故障 3停用；新增留空默认 0 */
    private Integer status;
}
