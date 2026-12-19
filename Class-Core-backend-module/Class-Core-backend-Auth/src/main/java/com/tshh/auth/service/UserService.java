package com.tshh.auth.service;

import com.tshh.auth.entity.dto.UserDto;
import com.tshh.auth.entity.dto.AdminBootstrapRequest;
import com.tshh.auth.entity.vo.CaptchaVO;

/**
 * 现有验证码及注册接口的业务契约，尚无实现。
 */
public interface UserService {
    CaptchaVO getCaptcha(String ip);

    boolean verifyCaptcha(String captchaKey, String captchaCode);

    void registerUser(UserDto userDto);

    void bootstrapAdmin(AdminBootstrapRequest request, String token);
}
