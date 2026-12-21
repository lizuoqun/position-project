package com.example.position.vo;

import com.example.position.entity.SysFile;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 文件上传结果
 */
@Data
public class SysFileVO {

    private Long id;

    private String fileName;

    private String objectName;

    private String bucket;

    /** 文件访问地址（后端代理读取 MinIO） */
    private String fileUrl;

    private Long fileSize;

    private String contentType;

    private String bizType;

    private Long bizId;

    private Long uploadUser;

    private LocalDateTime createdAt;

    public static SysFileVO from(SysFile file) {
        SysFileVO vo = new SysFileVO();
        vo.setId(file.getId());
        vo.setFileName(file.getFileName());
        vo.setObjectName(file.getObjectName());
        vo.setBucket(file.getBucket());
        vo.setFileUrl(file.getFileUrl());
        vo.setFileSize(file.getFileSize());
        vo.setContentType(file.getContentType());
        vo.setBizType(file.getBizType());
        vo.setBizId(file.getBizId());
        vo.setUploadUser(file.getUploadUser());
        vo.setCreatedAt(file.getCreatedAt());
        return vo;
    }
}
