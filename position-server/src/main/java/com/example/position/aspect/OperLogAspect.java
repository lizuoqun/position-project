package com.example.position.aspect;

import com.example.position.annotation.OperLog;
import com.example.position.common.IpUtils;
import com.example.position.entity.SysOperLog;
import com.example.position.entity.SysUser;
import com.example.position.security.CurrentUserResolver;
import com.example.position.service.OperLogService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.TextNode;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.validation.BindingResult;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 操作日志切面：拦截标注了 {@link OperLog} 的 Controller 方法，记录操作人、请求信息、脱敏参数、耗时与执行结果。
 * <ul>
 *     <li>业务成功/异常都会写日志；异常会继续向上抛出，由全局异常处理器返回</li>
 *     <li>密码、令牌等敏感参数自动脱敏为 {@code ******}；上传文件只记录文件名/大小/类型</li>
 *     <li>日志写入失败只打印告警日志，不影响主业务流程</li>
 * </ul>
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class OperLogAspect {

    /** 请求参数序列化后的最大字符数（request_param 为 TEXT，过长截断） */
    private static final int MAX_PARAM_LENGTH = 3000;
    /** 异常信息最大字符数 */
    private static final int MAX_ERROR_LENGTH = 2000;

    /** 敏感字段名（不区分大小写，包含即可命中）：password / newPassword / oldPassword / token / secret 等 */
    private static final Pattern SENSITIVE_KEY =
            Pattern.compile("(?i)(password|passwd|pwd|token|secret|authorization)");

    private final OperLogService operLogService;
    private final CurrentUserResolver currentUserResolver;
    private final ObjectMapper objectMapper;

    @Around("@annotation(operLog)")
    public Object around(ProceedingJoinPoint joinPoint, OperLog operLog) throws Throwable {
        long start = System.currentTimeMillis();
        HttpServletRequest request = currentRequest();
        // 在业务执行前序列化入参，避免业务方法对入参对象的二次修改影响记录
        String requestParam = serializeArgs(joinPoint.getArgs());
        try {
            Object result = joinPoint.proceed();
            saveOperLog(joinPoint, operLog, request, requestParam, 1, null, start);
            return result;
        } catch (Throwable ex) {
            saveOperLog(joinPoint, operLog, request, requestParam, 0, resolveErrorMsg(ex), start);
            throw ex;
        }
    }

    private HttpServletRequest currentRequest() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes servletAttributes) {
            return servletAttributes.getRequest();
        }
        return null;
    }

    private void saveOperLog(ProceedingJoinPoint joinPoint, OperLog operLog, HttpServletRequest request,
                             String requestParam, int status, String errorMsg, long start) {
        try {
            SysOperLog entity = new SysOperLog();
            entity.setModule(truncate(operLog.module(), 64));
            entity.setType(truncate(operLog.type(), 32));
            entity.setDescription(truncate(operLog.description(), 255));
            entity.setMethod(truncate(joinPoint.getSignature().getDeclaringTypeName()
                    + "." + joinPoint.getSignature().getName(), 255));
            entity.setRequestParam(requestParam);
            entity.setStatus(status);
            entity.setErrorMsg(truncate(errorMsg, MAX_ERROR_LENGTH));
            entity.setCostMs((int) Math.min(System.currentTimeMillis() - start, Integer.MAX_VALUE));
            entity.setOperTime(LocalDateTime.now());

            if (request != null) {
                entity.setRequestUrl(truncate(request.getRequestURI(), 512));
                entity.setIp(truncate(IpUtils.resolveClientIp(request), 64));
                entity.setUserAgent(truncate(request.getHeader("User-Agent"), 255));
                fillOperator(entity, request);
            }
            operLogService.save(entity);
        } catch (Exception e) {
            // 日志写入失败不能影响业务结果
            log.warn("写入操作日志失败 module={}, type={}, description={}: {}",
                    operLog.module(), operLog.type(), operLog.description(), e.getMessage());
        }
    }

    /**
     * 解析当前操作人：未登录/令牌失效（匿名访问管理接口、公开接口）时不记录操作人
     */
    private void fillOperator(SysOperLog entity, HttpServletRequest request) {
        try {
            SysUser user = currentUserResolver.requireCurrentUser(request);
            entity.setUserId(user.getId());
            entity.setUsername(truncate(user.getUsername(), 64));
        } catch (Exception e) {
            log.debug("操作日志未解析到当前登录用户: {}", e.getMessage());
        }
    }

    /**
     * 序列化方法入参：过滤 Servlet 对象与校验结果，文件仅记录元信息，敏感字段脱敏后截断
     */
    private String serializeArgs(Object[] args) {
        if (args == null || args.length == 0) {
            return null;
        }
        List<Object> loggable = new ArrayList<>();
        for (Object arg : args) {
            if (arg == null) {
                loggable.add(null);
            } else if (arg instanceof ServletRequest || arg instanceof ServletResponse
                    || arg instanceof BindingResult) {
                continue;
            } else if (arg instanceof MultipartFile file) {
                Map<String, Object> meta = new LinkedHashMap<>();
                meta.put("fileName", file.getOriginalFilename());
                meta.put("size", file.getSize());
                meta.put("contentType", file.getContentType());
                loggable.add(meta);
            } else {
                loggable.add(arg);
            }
        }
        if (loggable.isEmpty()) {
            return null;
        }
        try {
            JsonNode node = objectMapper.valueToTree(
                    loggable.size() == 1 ? loggable.get(0) : loggable);
            maskSensitive(node);
            return truncate(objectMapper.writeValueAsString(node), MAX_PARAM_LENGTH);
        } catch (Exception e) {
            // 序列化失败时不回退输出原始参数，避免敏感信息泄露
            log.warn("操作日志参数序列化失败: {}", e.getMessage());
            return "参数序列化失败";
        }
    }

    /**
     * 递归将敏感字段值替换为 ******（对象/数组均处理）
     */
    private void maskSensitive(JsonNode node) {
        if (node == null) {
            return;
        }
        if (node.isObject()) {
            ObjectNode objectNode = (ObjectNode) node;
            Iterator<Map.Entry<String, JsonNode>> fields = objectNode.fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> entry = fields.next();
                if (SENSITIVE_KEY.matcher(entry.getKey()).find()) {
                    entry.setValue(TextNode.valueOf("******"));
                } else {
                    maskSensitive(entry.getValue());
                }
            }
        } else if (node.isArray()) {
            for (JsonNode item : node) {
                maskSensitive(item);
            }
        }
    }

    private String resolveErrorMsg(Throwable ex) {
        String message = ex.getMessage();
        if (message != null && !message.isBlank()) {
            return message;
        }
        return ex.getClass().getSimpleName();
    }

    private String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength - 3) + "...";
    }
}
