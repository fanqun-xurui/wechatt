package com.example.wechat.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName(value = "rent_car", autoResultMap = true)
public class RentCar {
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private String id;

    @TableField(value = "sort")
    private Integer sort;

    @TableField(value = "name")
    private String name;

    @TableField(value = "town")
    private String town;

    @TableField(value = "car_type")
    private String carType;

    @TableField(value = "price_info")
    private String priceInfo;

    @TableField(value = "scope")
    private String scope;

    @TableField(value = "address")
    private String address;

    @TableField(value = "longitude")
    private BigDecimal longitude;

    @TableField(value = "latitude")
    private BigDecimal latitude;

    @TableField(value = "cover_image")
    private String coverImage;

    @TableField(value = "rating")
    private BigDecimal rating;

    @TableField(value = "iphone")
    private String iphone;  // max 120 in DB
    private String description;

    /** JSON array of image URLs (multiple images) */
    @TableField(value = "images")
    private String images;

    /** 1=上架 0=下架 */
    @TableField(value = "status")
    private Integer status;

    /** manual / tencent_map */
    @TableField(value = "source")
    private String source;

    @TableField(value = "poi_id")
    private String poiId;

    @TableField(value = "created_at", fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createdAt;

    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updatedAt;
}
