package com.healthboot.config;

import org.apache.dubbo.config.annotation.Reference;
import com.healthboot.service.SetmealService;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

import java.time.LocalDateTime;


@Configuration      //1.主要用于标记配置类，兼备Component的效果。
@EnableScheduling   // 2.开启定时任务
public class CleanImagesConfig {

    @Reference
    private SetmealService setmealService;

    /**
     * 每天凌晨1点执行一次
     */
//    @Scheduled(cron = "0/5 * * * * ?")//每隔5秒执行一次   用于测试
    @Scheduled(cron = "0 0 1 * * ?")
    private void configureTasks() {
        setmealService.cleanImages();
        System.err.println("执行静态定时任务时间: " + LocalDateTime.now());
    }
}
