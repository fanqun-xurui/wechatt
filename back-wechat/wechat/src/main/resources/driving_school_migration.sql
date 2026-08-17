-- ============================================
-- 驾校查询系统 — 数据库迁移脚本
-- 在 wechat 数据库执行这些建表语句
-- ============================================

-- 1. 驾照类型字典表
CREATE TABLE IF NOT EXISTS license_types (
    id VARCHAR(32) PRIMARY KEY,
    type_name VARCHAR(20) NOT NULL UNIQUE COMMENT '驾照类型名称，如 C1、C2',
    sort_order INT NOT NULL DEFAULT 0 COMMENT '排序序号',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='驾照类型字典';

-- 2. 驾校信息主表
CREATE TABLE IF NOT EXISTS driving_schools (
    id VARCHAR(32) PRIMARY KEY,
    name VARCHAR(100) NOT NULL COMMENT '驾校名称',
    province VARCHAR(20) NOT NULL DEFAULT '' COMMENT '省',
    city VARCHAR(30) NOT NULL DEFAULT '' COMMENT '市',
    district VARCHAR(30) NOT NULL DEFAULT '' COMMENT '区/县',
    town VARCHAR(30) NOT NULL DEFAULT '' COMMENT '镇/街道',
    address_detail VARCHAR(200) NOT NULL DEFAULT '' COMMENT '详细地址',
    longitude DECIMAL(10,7) NULL COMMENT '经度',
    latitude DECIMAL(10,7) NULL COMMENT '纬度',
    cover_image VARCHAR(500) NOT NULL DEFAULT '' COMMENT '封面图',
    rating DECIMAL(3,1) NOT NULL DEFAULT 0.0 COMMENT '评分',
    phone VARCHAR(32) NOT NULL DEFAULT '' COMMENT '联系电话',
    description TEXT NOT NULL COMMENT '驾校简介',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '1-上架 0-下架',
    source VARCHAR(20) NOT NULL DEFAULT 'manual' COMMENT 'manual/tencent_map',
    poi_id VARCHAR(50) NULL COMMENT '腾讯地图POI ID',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_status_town (status, town),
    KEY idx_rating (rating)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='驾校信息主表';

-- 3. 驾校-驾照类型关联表
CREATE TABLE IF NOT EXISTS school_license (
    id VARCHAR(32) PRIMARY KEY,
    school_id VARCHAR(32) NOT NULL,
    license_type_id VARCHAR(32) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_school_license (school_id, license_type_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='驾校可培训驾照类型关联';

-- 4. 驾校图片表
CREATE TABLE IF NOT EXISTS school_images (
    id VARCHAR(32) PRIMARY KEY,
    school_id VARCHAR(32) NOT NULL,
    image_url VARCHAR(500) NOT NULL COMMENT '图片地址',
    is_cover TINYINT NOT NULL DEFAULT 0 COMMENT '是否为封面',
    sort_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='驾校图片表';

-- 预置驾照类型
INSERT IGNORE INTO license_types (id, type_name, sort_order) VALUES
    (REPLACE(UUID(),'-',''), 'A1', 1), (REPLACE(UUID(),'-',''), 'A2', 2), (REPLACE(UUID(),'-',''), 'A3', 3),
    (REPLACE(UUID(),'-',''), 'B1', 4), (REPLACE(UUID(),'-',''), 'B2', 5),
    (REPLACE(UUID(),'-',''), 'C1', 6), (REPLACE(UUID(),'-',''), 'C2', 7),
    (REPLACE(UUID(),'-',''), 'C3', 8), (REPLACE(UUID(),'-',''), 'C4', 9),
    (REPLACE(UUID(),'-',''), 'C5', 10), (REPLACE(UUID(),'-',''), 'C6', 11),
    (REPLACE(UUID(),'-',''), 'D', 12), (REPLACE(UUID(),'-',''), 'E', 13),
    (REPLACE(UUID(),'-',''), 'F', 14), (REPLACE(UUID(),'-',''), 'M', 15),
    (REPLACE(UUID(),'-',''), 'N', 16), (REPLACE(UUID(),'-',''), 'P', 17);
