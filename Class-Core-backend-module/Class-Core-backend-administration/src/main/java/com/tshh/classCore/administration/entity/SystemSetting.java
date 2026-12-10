package com.tshh.classCore.administration.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

/**
 * 系统参数键值；setting_value 以 JSON 保存配置值。
 */
@Data
@TableName("system_setting")
public class SystemSetting {
        /** 系统配置项唯一键。 */
@TableId(value = "setting_key", type = IdType.INPUT)
    private String settingKey;
    /** 配置值，使用 JSON 表达字符串、数字、布尔值或对象。 */
    private String settingValue;
    /** 记录最后更新时间。 */
    private LocalDateTime updatedAt;
}
