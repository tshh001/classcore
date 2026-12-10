package com.tshh.classcore.module.auth.platform;

public interface MiniProgramIdentityProvider {

    PlatformIdentity exchangeAuthorizationCode(String code);
}
