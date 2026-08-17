package com.example.wechat.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName(value = "work_notice", autoResultMap = true)
public class WorkNotice {
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private String id;

    @TableField(value = "sort")
    private Integer sort;

    //发布时间
    @TableField(value = "time")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime time;

    //发布人
    @TableField(value = "name")
    private String name;

    @TableField(value = "title")
    private String title;

    @TableField(value = "content")
    private String content;

    //0=普通 1=紧急
    @TableField(value = "type")
    private String type;

    // ===================== 置顶核心字段 =====================
    // 是否置顶 0=否 1=是
    @TableField(value = "is_top")
    private Integer isTop;

    // 置顶排序号（越大越靠前）
    @TableField(value = "top_sort")
    private Integer topSort;
    // ======================================================


    @TableField(value = "created_at", fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createdAt;

    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updatedAt;
}