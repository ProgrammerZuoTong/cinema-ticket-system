package com.guangyu.cinema.common.constant;

/**
 * 业务常量
 */
public class CommonConstant {

    private CommonConstant() {
    }

    /** 请求头名称 */
    public static final String TOKEN_HEADER = "Authorization";
    /** Token 前缀 */
    public static final String TOKEN_PREFIX = "Bearer ";

    /** 角色 */
    public static final String ROLE_USER = "USER";
    public static final String ROLE_ADMIN = "ADMIN";

    /** 电影分类分隔符 */
    public static final String CATEGORY_SEPARATOR = ",";
}
