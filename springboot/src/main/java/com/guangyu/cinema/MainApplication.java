package com.guangyu.cinema;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 光屿电影购票系统启动类
 */
@SpringBootApplication
@MapperScan("com.guangyu.cinema.mapper")
@EnableScheduling
public class MainApplication {

    public static void main(String[] args) {
        SpringApplication.run(MainApplication.class, args);
        System.out.println("\n==============================================================");
        System.out.println("  光屿电影后端启动成功！");
        System.out.println("  接口地址：http://localhost:8080");
        System.out.println("  接口文档：http://localhost:8080/doc.html");
        System.out.println("==============================================================\n");
    }
}
