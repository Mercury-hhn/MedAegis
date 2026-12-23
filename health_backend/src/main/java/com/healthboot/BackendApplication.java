package com.healthboot;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * @Author: WangYunHui
 * @Date: 2021/7/19 17:02
 */
@SpringBootApplication(scanBasePackages = "com.healthboot")
@EnableTransactionManagement
@EnableDubbo(scanBasePackages = "com.healthboot")
public class BackendApplication {
    public static void main(String[] args) {
        SpringApplication.run(BackendApplication.class, args);
    }
}
