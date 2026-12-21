package com.example.position.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.position.common.BusinessException;
import com.example.position.entity.SysFile;
import com.example.position.entity.SysUser;
import com.example.position.mapper.SysFileMapper;
import com.example.position.mapper.SysUserMapper;
import com.example.position.vo.SysFileVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 文件服务：上传到 MinIO、写 sys_file 元数据、按文件ID读取
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FileService {

    /** 图片类业务：最大 5MB */
    private static final long MAX_IMAGE_SIZE = 5 * 1024 * 1024L;

    /** 附件类业务：最大 20MB */
    private static final long MAX_ATTACHMENT_SIZE = 20 * 1024 * 1024L;

    /** 支持的业务类型 */
    private static final Set<String> SUPPORTED_BIZ_TYPES = Set.of("avatar", "device_image", "attachment");

    /** 图片类业务类型：校验图片格式 */
    private static final Set<String> IMAGE_BIZ_TYPES = Set.of("avatar", "device_image");

    private static final Set<String> IMAGE_EXTENSIONS = Set.of("jpg", "jpeg", "png", "gif", "webp", "bmp");

    private static final Set<String> ATTACHMENT_EXTENSIONS = Set.of(
            "jpg", "jpeg", "png", "gif", "webp", "bmp",
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "csv", "zip", "rar", "7z");

    private static final Map<String, String> IMAGE_MIME_TYPES = Map.of(
            "jpg", "image/jpeg",
            "png", "image/png",
            "gif", "image/gif",
            "webp", "image/webp",
            "bmp", "image/bmp");

    private static final DateTimeFormatter MONTH_PATH = DateTimeFormatter.ofPattern("yyyy/MM");

    private final SysFileMapper fileMapper;
    private final SysUserMapper userMapper;
    private final MinioStorageService minioStorageService;

    @Value("${server.servlet.context-path:}")
    private String contextPath;

    /**
     * 上传文件：校验 -> 上传 MinIO -> 写入 sys_file -> 返回访问地址
     *
     * @param file    上传文件
     * @param bizType 业务类型，默认 avatar
     * @param userId  上传用户ID
     */
    @Transactional(rollbackFor = Exception.class)
    public SysFileVO upload(MultipartFile file, String bizType, Long userId) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择要上传的文件");
        }
        String type = StringUtils.hasText(bizType) ? bizType.trim() : "avatar";
        if (!SUPPORTED_BIZ_TYPES.contains(type)) {
            throw new BusinessException("不支持的业务类型：" + type);
        }

        boolean image = IMAGE_BIZ_TYPES.contains(type);
        long maxSize = image ? MAX_IMAGE_SIZE : MAX_ATTACHMENT_SIZE;
        if (file.getSize() > maxSize) {
            throw new BusinessException(image ? "图片大小不能超过 5MB" : "附件大小不能超过 20MB");
        }

        String ext;
        String contentType;
        if (image) {
            // 扩展名 + 文件头双重校验，防止改后缀伪装图片
            String originalExt = extensionOf(file.getOriginalFilename());
            if (!IMAGE_EXTENSIONS.contains(originalExt)) {
                throw new BusinessException("仅支持 JPG/PNG/GIF/WEBP/BMP 格式图片");
            }
            ext = detectImageExtension(readHead(file, 16));
            if (ext == null) {
                throw new BusinessException("文件内容不是有效的图片格式");
            }
            contentType = IMAGE_MIME_TYPES.get(ext);
        } else {
            ext = extensionOf(file.getOriginalFilename());
            if (!ATTACHMENT_EXTENSIONS.contains(ext)) {
                throw new BusinessException("不支持的附件格式");
            }
            contentType = StringUtils.hasText(file.getContentType())
                    ? file.getContentType() : "application/octet-stream";
        }

        String bucket = minioStorageService.resolveBucket(type);
        // 对象命名规则：{bizType}/{yyyy}/{MM}/{uuid}.{ext}
        String objectName = type + "/" + LocalDate.now().format(MONTH_PATH) + "/"
                + UUID.randomUUID().toString().replace("-", "") + "." + ext;

        try (InputStream in = file.getInputStream()) {
            minioStorageService.upload(bucket, objectName, in, file.getSize(), contentType);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("读取上传文件流失败 object={}", objectName, e);
            throw new BusinessException(500, "文件上传失败，请稍后重试");
        }

        SysFile entity = new SysFile();
        entity.setFileName(sanitizeFileName(file.getOriginalFilename(), ext));
        entity.setObjectName(objectName);
        entity.setBucket(bucket);
        entity.setFileSize(file.getSize());
        entity.setContentType(contentType);
        entity.setBizType(type);
        entity.setBizId(userId);
        entity.setUploadUser(userId);
        entity.setCreatedAt(LocalDateTime.now());
        try {
            fileMapper.insert(entity);
        } catch (Exception e) {
            log.error("保存文件元数据失败，回滚 MinIO 对象 object={}", objectName, e);
            minioStorageService.removeObject(bucket, objectName);
            throw new BusinessException(500, "文件保存失败，请稍后重试");
        }

        String fileUrl = buildFileUrl(entity.getId());
        entity.setFileUrl(fileUrl);
        fileMapper.updateById(entity);
        return SysFileVO.from(entity);
    }

    /**
     * 按文件ID查询元数据，不存在抛出 404
     */
    public SysFile requireFile(Long id) {
        SysFile file = fileMapper.selectById(id);
        if (file == null) {
            throw new BusinessException(404, "文件不存在");
        }
        return file;
    }

    /**
     * 清理不再使用的旧头像：删除 MinIO 对象与 sys_file 记录（失败仅记录日志，不影响主业务）
     * <p>仅处理本系统上传的 avatar 文件；若仍有用户引用该地址则跳过。</p>
     */
    public void cleanupAvatarIfUnused(String fileUrl) {
        Long fileId = parseFileId(fileUrl);
        if (fileId == null) {
            return;
        }
        try {
            SysFile file = fileMapper.selectById(fileId);
            if (file == null || !"avatar".equals(file.getBizType())) {
                return;
            }
            Long refs = userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                    .eq(SysUser::getAvatar, fileUrl));
            if (refs != null && refs > 0) {
                return;
            }
            minioStorageService.removeObject(file.getBucket(), file.getObjectName());
            fileMapper.deleteById(fileId);
        } catch (Exception e) {
            log.warn("清理旧头像文件失败 fileUrl={}: {}", fileUrl, e.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // 内部方法
    // ------------------------------------------------------------------

    private String buildFileUrl(Long fileId) {
        return normalizedContextPath() + "/file/" + fileId;
    }

    private String normalizedContextPath() {
        if (!StringUtils.hasText(contextPath)) {
            return "";
        }
        String path = contextPath.trim();
        if (!path.startsWith("/")) {
            path = "/" + path;
        }
        while (path.endsWith("/")) {
            path = path.substring(0, path.length() - 1);
        }
        return path;
    }

    private Long parseFileId(String fileUrl) {
        if (!StringUtils.hasText(fileUrl)) {
            return null;
        }
        String prefix = normalizedContextPath() + "/file/";
        if (!fileUrl.startsWith(prefix)) {
            return null;
        }
        try {
            return Long.valueOf(fileUrl.substring(prefix.length()));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String extensionOf(String filename) {
        if (!StringUtils.hasText(filename)) {
            return "";
        }
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return "";
        }
        return filename.substring(dot + 1).trim().toLowerCase();
    }

    private String sanitizeFileName(String originalFilename, String ext) {
        String name = StringUtils.hasText(originalFilename) ? originalFilename.trim() : "";
        name = name.replace('\\', '/');
        int slash = name.lastIndexOf('/');
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        if (name.isEmpty()) {
            name = "file." + ext;
        }
        return name.length() > 255 ? name.substring(0, 255) : name;
    }

    private byte[] readHead(MultipartFile file, int maxLength) {
        try (InputStream in = file.getInputStream()) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[32];
            int total = 0;
            int read;
            while (total < maxLength && (read = in.read(buffer, 0, Math.min(buffer.length, maxLength - total))) != -1) {
                out.write(buffer, 0, read);
                total += read;
            }
            return out.toByteArray();
        } catch (Exception e) {
            throw new BusinessException("读取上传文件失败");
        }
    }

    /**
     * 根据文件头魔数识别图片真实格式
     */
    private String detectImageExtension(byte[] head) {
        if (head == null) {
            return null;
        }
        // JPEG: FF D8 FF
        if (head.length >= 3
                && (head[0] & 0xFF) == 0xFF && (head[1] & 0xFF) == 0xD8 && (head[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        // PNG: 89 50 4E 47 0D 0A 1A 0A
        if (head.length >= 8
                && (head[0] & 0xFF) == 0x89 && head[1] == 'P' && head[2] == 'N' && head[3] == 'G'
                && (head[4] & 0xFF) == 0x0D && (head[5] & 0xFF) == 0x0A
                && (head[6] & 0xFF) == 0x1A && (head[7] & 0xFF) == 0x0A) {
            return "png";
        }
        // GIF: GIF8
        if (head.length >= 4 && head[0] == 'G' && head[1] == 'I' && head[2] == 'F' && head[3] == '8') {
            return "gif";
        }
        // WEBP: RIFF....WEBP
        if (head.length >= 12
                && head[0] == 'R' && head[1] == 'I' && head[2] == 'F' && head[3] == 'F'
                && head[8] == 'W' && head[9] == 'E' && head[10] == 'B' && head[11] == 'P') {
            return "webp";
        }
        // BMP: BM
        if (head.length >= 2 && head[0] == 'B' && head[1] == 'M') {
            return "bmp";
        }
        return null;
    }
}
