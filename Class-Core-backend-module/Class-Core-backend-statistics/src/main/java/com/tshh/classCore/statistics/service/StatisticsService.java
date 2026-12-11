package com.tshh.classCore.statistics.service;

import cn.dev33.satoken.util.SaResult;
import java.math.BigDecimal;
import java.util.List;
import com.tshh.classCore.statistics.entity.dto.StatisticsDtos.*;

/**
 * 研讨、投票、测验参与情况及知识点表现统计。
 * 仅统计授权范围内的数据；未批改成绩不计入平均分。
 */
public interface StatisticsService {
    SaResult quiz(String quizId);

    SaResult course(String courseId);

    SaResult learningRecords(String courseId);

    SaResult overview(String semester, String departmentId);
}
