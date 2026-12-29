package com.guangyu.cinema.config;

import com.guangyu.cinema.security.AdminAuthInterceptor;
import com.guangyu.cinema.security.JwtAuthInterceptor;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.HandlerTypePredicate;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.PathMatchConfigurer;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Web MVC 配置：接口统一前缀 /api/gy/v1 + 拦截器注册 + 静态资源（上传文件）映射 + OpenAPI 文档信息
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    /** 光屿电影接口统一前缀（仅作用于本项目 Controller，不影响 /uploads、/doc.html、/v3/api-docs） */
    public static final String API_PREFIX = "/api/gy/v1";

    private final JwtAuthInterceptor jwtAuthInterceptor;
    private final AdminAuthInterceptor adminAuthInterceptor;

    @Value("${app.upload-dir:../uploads}")
    private String uploadDir;

    public WebMvcConfig(JwtAuthInterceptor jwtAuthInterceptor, AdminAuthInterceptor adminAuthInterceptor) {
        this.jwtAuthInterceptor = jwtAuthInterceptor;
        this.adminAuthInterceptor = adminAuthInterceptor;
    }

    @Override
    public void configurePathMatch(PathMatchConfigurer configurer) {
        configurer.addPathPrefix(API_PREFIX,
                HandlerTypePredicate.forBasePackage("com.guangyu.cinema.controller"));
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 认证拦截器（order=1）
        registry.addInterceptor(jwtAuthInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns("/doc.html", "/webjars/**", "/v3/api-docs/**", "/swagger-ui/**",
                        "/favicon.ico", "/error", "/uploads/**")
                .order(1);
        // 管理员鉴权拦截器（order=2）：仅管理端接口
        registry.addInterceptor(adminAuthInterceptor)
                .addPathPatterns(API_PREFIX + "/admin/**")
                .order(2);
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path absolute = Paths.get(uploadDir).toAbsolutePath().normalize();
        String location = absolute.toUri().toString();
        if (!location.endsWith("/")) {
            location = location + "/";
        }
        registry.addResourceHandler("/uploads/**").addResourceLocations(location);
        // Knife4j 静态资源
        registry.addResourceHandler("/doc.html").addResourceLocations("classpath:/META-INF/resources/");
        registry.addResourceHandler("/webjars/**").addResourceLocations("classpath:/META-INF/resources/webjars/");
    }

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("光屿电影 API 文档")
                .description("光屿电影在线购票系统接口文档（统一前缀 /api/gy/v1，前台 /portal + 后台 /admin）")
                .version("2.0.0")
                .contact(new Contact().name("GUANGYU CINEMA")));
    }
}
