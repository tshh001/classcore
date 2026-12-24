package com.tshh.classCore;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.core.env.Environment;
import org.springframework.util.StringUtils;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication(scanBasePackages = {"com.tshh.classCore", "com.tshh.classcore", "com.tshh.auth"})
@OpenAPIDefinition(info = @Info(
        title = "知序 Class-Core API",
        version = "1.0",
        description = "知序学习平台服务端接口"
))
@EnableScheduling
@EnableAsync
@MapperScan(basePackages = {"com.tshh.classCore", "com.tshh.auth"}, annotationClass = Mapper.class)
public class ClassCoreApplication {
    public static void main(String[] args) {
        SpringApplication application = new SpringApplication(ClassCoreApplication.class);
        application.addInitializers(context -> {
            Environment environment = context.getEnvironment();
            requireSetting(environment, "spring.datasource.password", "CLASSCORE_DB_ROOT_PASSWORD");
            requireSetting(environment, "sa-token.jwt-secret-key", "CLASSCORE_SATOKEN_JWT_SECRET");
        });
        application.run(args);
    }

    private static void requireSetting(Environment environment, String property, String variable) {
        if (!StringUtils.hasText(environment.getRequiredProperty(property))) {
            throw new IllegalStateException("Set " + variable + " before starting ClassCore");
        }
    }
}
