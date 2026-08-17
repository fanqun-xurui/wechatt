package com.example.wechat.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("bluecard_parking_snapshot")
public class BluecardParkingSnapshot {

    @TableId(value = "park_number", type = IdType.INPUT)
    private String parkNumber;

    @TableField("park_name")
    private String parkName;

    @TableField("space_count")
    private Integer spaceCount;

    @TableField("free_space_count")
    private Integer freeSpaceCount;

    @TableField("book_space_count")
    private Integer bookSpaceCount;

    @TableField("book_in_park_count")
    private Integer bookInParkCount;

    @TableField("payload_hash")
    private String payloadHash;

    @TableField("source_address")
    private String sourceAddress;

    @TableField("received_at")
    private LocalDateTime receivedAt;

    @TableField("created_at")
    private LocalDateTime createdAt;

    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
