package com.tshh.auth.service.impl;

import cn.dev33.satoken.util.SaResult;
import java.util.List;
import com.tshh.auth.entity.dto.IdentityDtos.*;
import com.tshh.auth.service.IdentityService;
import com.tshh.classCore.common.exception.FeatureNotImplementedException;
import org.springframework.stereotype.Service;

@Service
public class IdentityServiceImpl implements IdentityService {
    @Override
    public SaResult login(LoginRequest request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult logout() {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult currentUser() {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult profile() {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult updateProfile(ProfileUpdate request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult updatePassword(PasswordUpdate request) {
        throw new FeatureNotImplementedException();
    }
}
