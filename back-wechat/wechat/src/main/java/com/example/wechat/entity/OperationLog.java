package com.example.wechat.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("operation_log")
public class OperationLog {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private String id;

    @TableField("operator_id")
    private String operatorId;

    @TableField("user_name")
    private String userName;

    @TableField("real_name")
    private String realName;

    @TableField("action")
    private String action;

    @TableField("module_name")
    private String moduleName;

    @TableField("request_path")
    private String requestPath;

    @TableField("operation_time")
    private LocalDateTime operationTime;
}
