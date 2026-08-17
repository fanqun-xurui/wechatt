package com.example.wechat.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("bluecard_parking_area_snapshot")
public class BluecardParkingAreaSnapshot {

    @TableId(value = "id", type = IdType.INPUT)
    private String id;

    @TableField("park_number")
    private String parkNumber;

    @TableField("area_id")
    private Integer areaId;

    @TableField("area_name")
    private String areaName;

    @TableField("space_count")
    private Integer spaceCount;

    @TableField("free_space_count")
    private Integer freeSpaceCount;

    @TableField("book_space_count")
    private Integer bookSpaceCount;

    @TableField("book_in_park_count")
    private Integer bookInParkCount;

    @TableField("received_at")
    private LocalDateTime receivedAt;
}
