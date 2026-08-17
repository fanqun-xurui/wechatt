package com.example.wechat.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName(value = "learn_driving", autoResultMap = true)
public class LearnDriving {
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private String id;

    @TableField(value = "sort")
    private Integer sort;

    //驾校名称
    @TableField(value = "name")
    private String name;

    //地址
    @TableField(value = "location")
    private String location;

    //联系电话
    @TableField(value = "iphone")
    private String iphone;

    //培训资质  非必填
    @TableField(value = "training_credentials")
    private String trainingCredentials;

    @TableField(value = "created_at", fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createdAt;

    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updatedAt;
}