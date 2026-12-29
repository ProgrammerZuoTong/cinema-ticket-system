package com.guangyu.cinema.common.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 光屿电影后台操作审计注解：标注在后台写操作接口方法上，成功后记录操作日志
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface GyAudit {

    /** 模块名，如「电影管理」 */
    String module();

    /** 动作名，如「新增」「删除」「取消排片」 */
    String action();
}
