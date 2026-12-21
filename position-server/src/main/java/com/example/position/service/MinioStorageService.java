package com.example.position.service;

import com.example.position.common.BusinessException;
import com.example.position.config.MinioProperties;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.GetObjectResponse;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.errors.ErrorResponseException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.InputStream;

/**
 * MinIO 对象存储底层操作封装（上传 / 读取 / 删除）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MinioStorageService {

    private final MinioClient minioClient;
    private final MinioProperties minioProperties;

    /**
     * 根据业务类型解析存储桶名
     */
    public String resolveBucket(String bizType) {
        String bucket = minioProperties.getBuckets() == null ? null : minioProperties.getBuckets().get(bizType);
        if (!StringUtils.hasText(bucket)) {
            throw new BusinessException("不支持的业务类型：" + bizType);
        }
        return bucket;
    }

    /**
     * 判断是否为头像桶（头像允许匿名读取，其余桶需登录后访问）
     */
    public boolean isAvatarBucket(String bucket) {
        String avatarBucket = minioProperties.getBuckets() == null
                ? null : minioProperties.getBuckets().get("avatar");
        return StringUtils.hasText(avatarBucket) && avatarBucket.equals(bucket);
    }

    /**
     * 上传对象；桶不存在时自动创建
     */
    public void upload(String bucket, String objectName, InputStream stream, long size, String contentType) {
        try {
            ensureBucketExists(bucket);
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectName)
                    .stream(stream, size, -1)
                    .contentType(contentType)
                    .build());
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("上传文件到 MinIO 失败 bucket={}, object={}", bucket, objectName, e);
            throw new BusinessException(500, "文件上传失败，请稍后重试");
        }
    }

    /**
     * 打开对象读取流；对象不存在时抛出 404 业务异常
     */
    public GetObjectResponse openObject(String bucket, String objectName) {
        try {
            return minioClient.getObject(GetObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectName)
                    .build());
        } catch (ErrorResponseException e) {
            log.warn("读取 MinIO 对象不存在 bucket={}, object={}, code={}",
                    bucket, objectName, e.errorResponse() == null ? null : e.errorResponse().code());
            throw new BusinessException(404, "文件不存在或已被删除");
        } catch (Exception e) {
            log.error("读取 MinIO 对象失败 bucket={}, object={}", bucket, objectName, e);
            throw new BusinessException(500, "文件读取失败，请稍后重试");
        }
    }

    /**
     * 删除对象（失败仅记录日志，不阻断业务）
     */
    public void removeObject(String bucket, String objectName) {
        try {
            minioClient.removeObject(RemoveObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectName)
                    .build());
        } catch (Exception e) {
            log.warn("删除 MinIO 对象失败 bucket={}, object={}: {}", bucket, objectName, e.getMessage());
        }
    }

    private void ensureBucketExists(String bucket) throws Exception {
        if (!minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
            minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            log.info("MinIO 存储桶不存在，已自动创建: {}", bucket);
        }
    }
}
