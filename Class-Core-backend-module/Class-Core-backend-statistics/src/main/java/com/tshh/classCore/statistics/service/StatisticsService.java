package com.tshh.classCore.statistics.service;

import cn.dev33.satoken.util.SaResult;
import java.math.BigDecimal;
import java.util.List;
import com.tshh.classCore.statistics.entity.dto.StatisticsDtos.*;

/**
 * TODO: 统计研讨、投票、测验参与情况和知识点正确率。
 * 仅统计授权范围内的数据；未批改成绩不能按零分计入平均分。
 */
public interface StatisticsService {
    SaResult quiz(String quizId);

    SaResult course(String courseId);

    SaResult learningRecords(String courseId);

    SaResult overview(String semester, String departmentId);
}
