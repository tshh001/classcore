package com.tshh.classCore.common.entity;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.util.List;

@Data
public class PageEntity<T> {

    // 当前页码
    @NotNull(message = "查询页码不能为空")
    @Positive(message = "查询页码必须大于0")
    private Long pageNum;

    // 每页显示的数据条数
    @NotNull(message = "每页数据条数不能为空")
    @Min(value = 5L, message = "每页数据条数不能小于5条")
    @Max(value = 100L, message = "每页数据条数不能大于100条")
    private Long pageSize;

    // 数据总条数
    private Long total;

    // 当前页数据
    private List<T> data;
}
