package com.example.wechat.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("parking_space_occupancy")
public class ParkingSpaceOccupancy {

    @TableId(value = "type_id", type = IdType.INPUT)
    @JsonProperty("type_id")
    private Integer typeId;

    @TableField("type_name")
    @JsonProperty("type_name")
    private String typeName;

    @TableField("type_alias")
    @JsonProperty("type_alias")
    private String typeAlias;

    @TableField("space_count")
    @JsonProperty("space_count")
    private Integer spaceCount;

    @TableField("space_ids")
    @JsonProperty("space_ids")
    private String spaceIds;

    @TableField("space_occupancy")
    @JsonProperty("space_occupancy")
    private Integer spaceOccupancy;

    @TableField("update_time")
    private LocalDateTime updateTime;
}

