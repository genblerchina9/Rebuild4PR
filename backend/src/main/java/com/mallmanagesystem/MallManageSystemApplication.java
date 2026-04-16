package com.mallmanagesystem;

import com.mallmanagesystem.service.ILoginService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 购物中心运营管理系统启动类
 *
 * @author System
 * @version 1.0.0
 * @since 2025-10-25
 */
@SpringBootApplication
@EnableCaching
@EnableAsync
@EnableScheduling
public class MallManageSystemApplication implements ApplicationRunner {

    public static void main(String[] args) {
        SpringApplication.run(MallManageSystemApplication.class, args);
        System.out.println("购物中心运营管理系统启动成功！");
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        // startup
    }
}