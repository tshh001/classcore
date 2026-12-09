package com.tshh.auth.service;

import cn.dev33.satoken.util.SaResult;
import java.util.List;
import com.tshh.auth.entity.dto.IdentityDtos.*;

public interface IdentityService {
    SaResult login(LoginRequest request);

    SaResult logout();

    SaResult currentUser();

    SaResult profile();

    SaResult updateProfile(ProfileUpdate request);

    SaResult updatePassword(PasswordUpdate request);
}
