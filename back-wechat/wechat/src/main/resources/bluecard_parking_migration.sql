-- 太仓站蓝卡心跳最新快照表（MySQL 8.x）
-- 上线前在 wechat 数据库执行一次。本设计只保留最新状态，不会每 30 秒新增历史行。

CREATE TABLE IF NOT EXISTS bluecard_parking_snapshot (
    park_number VARCHAR(64) NOT NULL COMMENT '蓝卡场库唯一编号',
    park_name VARCHAR(128) NOT NULL COMMENT '场库名称',
    space_count INT NOT NULL COMMENT '总车位数',
    free_space_count INT NOT NULL COMMENT '空闲车位数',
    book_space_count INT NOT NULL COMMENT '可预约车位数',
    book_in_park_count INT NOT NULL COMMENT '在场预约数',
    payload_hash CHAR(64) NOT NULL COMMENT '规范化请求 SHA-256，用于幂等判断',
    source_address VARCHAR(64) NOT NULL COMMENT '应用直接看到的来源地址',
    received_at DATETIME(3) NOT NULL COMMENT '最近一次有效推送时间',
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    PRIMARY KEY (park_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS bluecard_parking_area_snapshot (
    id VARCHAR(96) NOT NULL COMMENT 'parkNumber:areaId',
    park_number VARCHAR(64) NOT NULL COMMENT '蓝卡场库唯一编号',
    area_id INT NOT NULL COMMENT '区域唯一编号',
    area_name VARCHAR(128) NOT NULL COMMENT '区域名称',
    space_count INT NOT NULL COMMENT '区域总车位数',
    free_space_count INT NOT NULL COMMENT '区域空闲车位数',
    book_space_count INT NOT NULL COMMENT '区域可预约车位数',
    book_in_park_count INT NOT NULL COMMENT '区域在场预约数',
    received_at DATETIME(3) NOT NULL COMMENT '最近一次数据接收时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_bluecard_area (park_number, area_id),
    KEY idx_bluecard_area_park (park_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
