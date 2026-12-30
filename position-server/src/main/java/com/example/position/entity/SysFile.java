package com.example.position.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 文件存储元数据（文件本体存 MinIO，本表记录对象信息）
 */
@Data
@TableName("sys_file")
public class SysFile {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 原始文件名 */
    private String fileName;

    /** MinIO 对象名（含路径，如 avatar/2026/12/xxx.png） */
    private String objectName;

    /** 存储桶名 */
    private String bucket;

    /** 后端访问地址（如 /api/file/1），即业务表保存的文件地址 */
    private String fileUrl;

    /** 文件大小（字节） */
    private Long fileSize;

    /** MIME 类型 */
    private String contentType;

    /** 业务类型：avatar / device_image / attachment */
    private String bizType;

    /** 关联业务ID（如用户ID） */
    private Long bizId;

    /** 上传用户ID */
    private Long uploadUser;

    private LocalDateTime createdAt;

    @TableLogic
    private Integer deleted;
}
