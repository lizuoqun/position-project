package com.example.position.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * MinIO 对象存储配置（前缀 minio）
 */
@Data
@Component
@ConfigurationProperties(prefix = "minio")
public class MinioProperties {

    /** 内网 API 地址，如 http://localhost:9000 */
    private String endpoint = "http://localhost:9000";

    /** 对外访问域名（可选，当前文件统一由后端代理读取，不直接暴露 MinIO） */
    private String publicEndpoint;

    private String accessKey = "minioadmin";

    private String secretKey = "minioadmin123";

    /** 业务类型 -> 存储桶名：avatar / device / attachment */
    private Map<String, String> buckets = new HashMap<>();

    /** 私有桶预签名 URL 有效期（秒） */
    private long presignExpirySeconds = 3600;
}
