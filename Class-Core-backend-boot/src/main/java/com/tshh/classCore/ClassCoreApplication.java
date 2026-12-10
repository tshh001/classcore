package com.tshh.classCore;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.tshh")
public class ClassCoreApplication {
    public static void main(String[] args) {
        SpringApplication.run(ClassCoreApplication.class, args);
    }
}
