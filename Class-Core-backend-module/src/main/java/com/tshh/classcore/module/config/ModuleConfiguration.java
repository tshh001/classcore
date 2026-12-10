package com.tshh.classcore.module.config;

import com.tshh.classcore.module.auth.config.WechatProperties;
import com.tshh.classcore.module.captcha.config.CaptchaProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({WechatProperties.class, CaptchaProperties.class})
public class ModuleConfiguration {
}
