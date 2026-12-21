package com.example.position.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * TDengine 时序库配置（前缀 tdengine）
 */
@Data
@Component
@ConfigurationProperties(prefix = "tdengine")
public class TdengineProperties {

    /** JDBC URL，如 jdbc:TAOS-RS://localhost:6041/position_ts?user=root&password=taosdata&timezone=Asia/Shanghai */
    private String url;

    /** 驱动类名，RESTful 方式为 com.taosdata.jdbc.rs.RestfulDriver */
    private String driverClassName = "com.taosdata.jdbc.rs.RestfulDriver";

    private String username = "root";

    private String password = "taosdata";

    /** 轨迹库数据库名 */
    private String database = "position_ts";

    /** 数据保留天数 */
    private int keepDays = 365;
}
