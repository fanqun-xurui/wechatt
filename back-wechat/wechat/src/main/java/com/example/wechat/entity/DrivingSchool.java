package com.example.wechat.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName(value = "driving_schools", autoResultMap = true)
public class DrivingSchool {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private String id;

    @TableField(value = "name")
    private String name;

    @TableField(value = "province")
    private String province;

    @TableField(value = "city")
    private String city;

    @TableField(value = "district")
    private String district;

    @TableField(value = "town")
    private String town;

    @TableField(value = "address_detail")
    private String addressDetail;

    @TableField(value = "longitude")
    private BigDecimal longitude;

    @TableField(value = "latitude")
    private BigDecimal latitude;

    @TableField(value = "cover_image")
    private String coverImage;

    @TableField(value = "rating")
    private BigDecimal rating;

    @TableField(value = "phone")
    private String phone;

    @TableField(value = "description")
    private String description;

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
