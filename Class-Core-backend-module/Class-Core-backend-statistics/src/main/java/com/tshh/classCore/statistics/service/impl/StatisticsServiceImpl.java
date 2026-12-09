package com.tshh.classCore.statistics.service.impl;

import cn.dev33.satoken.util.SaResult;
import java.math.BigDecimal;
import java.util.List;
import com.tshh.classCore.statistics.entity.dto.StatisticsDtos.*;
import com.tshh.classCore.statistics.service.StatisticsService;
import com.tshh.classCore.common.exception.FeatureNotImplementedException;
import org.springframework.stereotype.Service;

@Service
public class StatisticsServiceImpl implements StatisticsService {
    @Override
    public SaResult quiz(String quizId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult course(String courseId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult learningRecords(String courseId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult overview(String semester, String departmentId) {
        throw new FeatureNotImplementedException();
    }
}
