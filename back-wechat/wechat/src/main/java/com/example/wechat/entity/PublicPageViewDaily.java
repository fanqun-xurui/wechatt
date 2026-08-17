package com.example.wechat.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("public_page_view_daily")
public class PublicPageViewDaily {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private String id;

    @TableField("statistic_date")
    private LocalDate statisticDate;

    @TableField("page_key")
    private String pageKey;

    @TableField("view_count")
    private Long viewCount;

    @TableField("created_at")
    private LocalDateTime createdAt;

    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
