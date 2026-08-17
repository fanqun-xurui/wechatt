package com.example.wechat.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName(value = "found_notice", autoResultMap = true)
public class FoundNotice {
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private String id;

    @TableField(value = "sort")
    private Integer sort;

    //拾取时间
    @TableField(value = "time")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime time;

    @TableField(value = "name")
    private String name;

    @TableField(value = "location")
    private String location;

    @TableField(value = "photo")
    private String photo;

    /**
     * JSON 数组，保存物品的全部图片地址；photo 始终保存第一张作为列表封面。
     */
    @TableField(value = "images")
    private String images;

    /**
     * API 使用的图片数组。数据库仍保存为 images JSON 文本，兼容现有表结构。
     */
    @TableField(exist = false)
    private List<String> imageUrls;

    //0:待认领 1：已认领
    @TableField(value = "status")
    private String status;

    @TableField(value = "created_at", fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createdAt;

    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updatedAt;
}
