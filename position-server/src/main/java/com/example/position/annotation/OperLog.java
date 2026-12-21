package com.example.position.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 操作日志注解：标注在 Controller 写操作方法上，由 {@code OperLogAspect} 统一记录操作日志到 sys_oper_log。
 * <p>登录/登出已有登录日志、设备位置上报为高频链路，均不标注此注解。</p>
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface OperLog {

    /** 操作模块，如：设备管理、用户管理 */
    String module();

    /** 操作类型，如：新增 / 修改 / 删除 / 导出 / 重置 / 授权 */
    String type();

    /** 操作描述，如：新增设备 */
    String description() default "";
}
