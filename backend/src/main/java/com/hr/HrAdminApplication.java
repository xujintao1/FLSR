package com.hr;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@MapperScan("com.hr.mapper")
@EnableScheduling
public class HrAdminApplication {
    public static void main(String[] args) {
        SpringApplication.run(HrAdminApplication.class, args);
        System.out.println("==========================================");
        System.out.println("   文件共享管理系统启动成功！");
        System.out.println("   访问地址: http://localhost:8080");
        System.out.println("==========================================");
    }
}
