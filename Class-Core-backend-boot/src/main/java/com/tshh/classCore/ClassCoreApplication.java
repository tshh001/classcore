package com.tshh.classCore;

import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication(scanBasePackages = {"com.tshh.classCore", "com.tshh.classcore", "com.tshh.auth"})
@EnableScheduling
@EnableAsync
@MapperScan(basePackages = {"com.tshh.classCore", "com.tshh.auth"}, annotationClass = Mapper.class)
public class ClassCoreApplication {
    public static void main(String[] args) {
        SpringApplication.run(ClassCoreApplication.class, args);
    }
}
