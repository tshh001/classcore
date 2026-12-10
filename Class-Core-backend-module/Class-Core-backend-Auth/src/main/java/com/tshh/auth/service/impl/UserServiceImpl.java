package com.tshh.auth.service.impl;

import com.tshh.auth.entity.dto.UserDto;
import com.tshh.auth.entity.vo.CaptchaVO;
import com.tshh.auth.service.UserService;
import com.tshh.classCore.common.exception.FeatureNotImplementedException;
import org.springframework.stereotype.Service;

@Service
public class UserServiceImpl implements UserService {
    @Override
    public CaptchaVO getCaptcha(String ip) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public void registerUser(UserDto userDto) {
        throw new FeatureNotImplementedException();
    }
}
