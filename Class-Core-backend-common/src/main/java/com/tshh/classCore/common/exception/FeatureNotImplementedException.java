package com.tshh.classCore.common.exception;

public class FeatureNotImplementedException extends RuntimeException {
    public FeatureNotImplementedException() {
        super("功能尚未实现");
    }
}
