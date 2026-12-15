package com.gx.tour;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

/**
 * 广西风景导览系统 后端启动类
 */
@EnableCaching
@SpringBootApplication
public class TourApplication {

    public static void main(String[] args) {
        SpringApplication.run(TourApplication.class, args);
        System.out.println("""

                ==========================================================
                  广西风景导览系统 后端服务已启动
                  接口地址: http://localhost:8080/api
                ==========================================================
                """);
    }
}
