package com.example.wechat.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("public_api_call_daily")
public class PublicApiCallDaily {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private String id;

    @TableField("statistic_date")
    private LocalDate statisticDate;

    @TableField("api_path")
    private String apiPath;

    @TableField("http_method")
    private String httpMethod;

    @TableField("call_count")
    private Long callCount;

    @TableField("created_at")
    private LocalDateTime createdAt;

    @TableField("updated_at")
    private LocalDateTime updatedAt;

    @TableField(exist = false)
    private String apiName;

    @TableField(exist = false)
    private String apiDescription;
}
