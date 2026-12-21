package com.example.position.controller;

import com.example.position.annotation.OperLog;
import com.example.position.common.Result;
import com.example.position.entity.SysFile;
import com.example.position.entity.SysUser;
import com.example.position.security.CurrentUserResolver;
import com.example.position.service.FileService;
import com.example.position.service.MinioStorageService;
import com.example.position.vo.SysFileVO;
import io.minio.GetObjectResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.time.Duration;

/**
 * 文件接口：上传到 MinIO、按文件ID读取展示
 */
@Slf4j
@RestController
@RequestMapping("/file")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;
    private final MinioStorageService minioStorageService;
    private final CurrentUserResolver currentUserResolver;

    /**
     * 上传文件（默认头像），文件本体写入 MinIO，元数据写入 sys_file
     */
    @PostMapping("/upload")
    @OperLog(module = "文件管理", type = "上传", description = "上传文件")
    public Result<SysFileVO> upload(@RequestParam("file") MultipartFile file,
                                    @RequestParam(value = "bizType", required = false, defaultValue = "avatar") String bizType,
                                    HttpServletRequest request) {
        SysUser current = currentUserResolver.requireCurrentUser(request);
        return Result.ok(fileService.upload(file, bizType, current.getId()));
    }

    /**
     * 按文件ID读取文件内容（从 MinIO 取流输出）
     * <p>头像公开可读（img 标签无法携带 Authorization 头）；其他业务文件需登录。</p>
     */
    @GetMapping("/{id}")
    public ResponseEntity<StreamingResponseBody> view(@PathVariable Long id, HttpServletRequest request) {
        SysFile file = fileService.requireFile(id);
        if (!minioStorageService.isAvatarBucket(file.getBucket())) {
            currentUserResolver.requireCurrentUser(request);
        }
        GetObjectResponse stream = minioStorageService.openObject(file.getBucket(), file.getObjectName());

        StreamingResponseBody body = out -> {
            try (stream) {
                stream.transferTo(out);
                out.flush();
            } catch (Exception e) {
                log.warn("输出文件流中断 id={}: {}", id, e.getMessage());
            }
        };

        ResponseEntity.BodyBuilder builder = ResponseEntity.ok()
                .contentType(resolveMediaType(file.getContentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePublic())
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline");
        if (file.getFileSize() != null && file.getFileSize() > 0) {
            builder.contentLength(file.getFileSize());
        }
        return builder.body(body);
    }

    private MediaType resolveMediaType(String contentType) {
        if (contentType != null && !contentType.isBlank()) {
            try {
                return MediaType.parseMediaType(contentType);
            } catch (Exception ignored) {
                // 非法类型回退为二进制流
            }
        }
        return MediaType.APPLICATION_OCTET_STREAM;
    }
}
