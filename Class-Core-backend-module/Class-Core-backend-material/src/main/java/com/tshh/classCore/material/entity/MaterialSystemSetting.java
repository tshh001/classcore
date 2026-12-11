package com.tshh.classCore.material.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("system_setting")
public class MaterialSystemSetting {
    @TableId(value = "setting_key", type = IdType.INPUT)
    private String settingKey;
    private String settingValue;
}
