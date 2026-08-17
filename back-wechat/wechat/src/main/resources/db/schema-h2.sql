-- H2 schema for wechat development (matches all JPA entities)

CREATE TABLE IF NOT EXISTS emergency_phone (
    id VARCHAR(32) NOT NULL PRIMARY KEY,
    sort INT,
    name VARCHAR(255),
    iphone VARCHAR(20),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS found_notice (
    id VARCHAR(32) NOT NULL PRIMARY KEY,
    sort INT,
    time TIMESTAMP NULL,
    name VARCHAR(255),
    location VARCHAR(255),
    photo VARCHAR(512),
    images TEXT NULL,
    status VARCHAR(20),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS learn_driving (
    id VARCHAR(64) NOT NULL PRIMARY KEY,
    sort INT DEFAULT 0,
    name VARCHAR(255) NOT NULL,
    location VARCHAR(500),
    iphone VARCHAR(50),
    training_credentials TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS rent_car (
    id VARCHAR(32) NOT NULL PRIMARY KEY,
    sort INT,
    name VARCHAR(255),
    town VARCHAR(30) NOT NULL DEFAULT '',
    car_type VARCHAR(255),
    price_info VARCHAR(500),
    scope VARCHAR(1000),
    address VARCHAR(200) NOT NULL DEFAULT '',
    longitude DECIMAL(10,7) NULL,
    latitude DECIMAL(10,7) NULL,
    cover_image VARCHAR(500) NOT NULL DEFAULT '',
    rating DECIMAL(3,1) NOT NULL DEFAULT 4.0,
    iphone VARCHAR(120),
    description TEXT,
    images TEXT NULL,
    status TINYINT NOT NULL DEFAULT 1,
    source VARCHAR(20) NOT NULL DEFAULT 'manual',
    poi_id VARCHAR(50) NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS repair_car (
    id VARCHAR(32) NOT NULL PRIMARY KEY,
    sort INT,
    name VARCHAR(255),
    town VARCHAR(30) NOT NULL DEFAULT '',
    address VARCHAR(500),
    longitude DECIMAL(10,7) NULL,
    latitude DECIMAL(10,7) NULL,
    cover_image VARCHAR(500) NOT NULL DEFAULT '',
    rating DECIMAL(3,1) NOT NULL DEFAULT 4.0,
    iphone VARCHAR(120),
    description TEXT,
    enterprise_credentials VARCHAR(1000),
    repair_scope VARCHAR(1000),
    images TEXT NULL,
    status TINYINT NOT NULL DEFAULT 1,
    source VARCHAR(20) NOT NULL DEFAULT 'manual',
    poi_id VARCHAR(50) NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS send_courier (
    id VARCHAR(32) NOT NULL PRIMARY KEY,
    sort INT,
    name VARCHAR(255),
    logo VARCHAR(500),
    url VARCHAR(500),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS app_user (
    id VARCHAR(255) NOT NULL PRIMARY KEY,
    user_name VARCHAR(255),
    real_name VARCHAR(255),
    permission VARCHAR(255),
    password VARCHAR(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS work_notice (
    id VARCHAR(32) NOT NULL PRIMARY KEY,
    sort INT,
    time TIMESTAMP NULL,
    name VARCHAR(50),
    title VARCHAR(255),
    content TEXT,
    type VARCHAR(10),
    is_top INT DEFAULT 0,
    top_sort INT DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS parking_space_occupancy (
    type_id INT NOT NULL PRIMARY KEY,
    type_name VARCHAR(100),
    type_alias VARCHAR(100),
    space_count INT,
    space_ids TEXT,
    space_occupancy INT,
    update_time TIMESTAMP
);

CREATE TABLE IF NOT EXISTS bluecard_parking_snapshot (
    park_number VARCHAR(64) NOT NULL PRIMARY KEY,
    park_name VARCHAR(128) NOT NULL,
    space_count INT NOT NULL,
    free_space_count INT NOT NULL,
    book_space_count INT NOT NULL,
    book_in_park_count INT NOT NULL,
    payload_hash CHAR(64) NOT NULL,
    source_address VARCHAR(64) NOT NULL,
    received_at TIMESTAMP(3) NOT NULL,
    created_at TIMESTAMP(3) NOT NULL,
    updated_at TIMESTAMP(3) NOT NULL
);

CREATE TABLE IF NOT EXISTS bluecard_parking_area_snapshot (
    id VARCHAR(96) NOT NULL PRIMARY KEY,
    park_number VARCHAR(64) NOT NULL,
    area_id INT NOT NULL,
    area_name VARCHAR(128) NOT NULL,
    space_count INT NOT NULL,
    free_space_count INT NOT NULL,
    book_space_count INT NOT NULL,
    book_in_park_count INT NOT NULL,
    received_at TIMESTAMP(3) NOT NULL,
    UNIQUE (park_number, area_id)
);

CREATE INDEX IF NOT EXISTS idx_bluecard_area_park
    ON bluecard_parking_area_snapshot (park_number);

-- ====== 驾校查询系统新表 ======

CREATE TABLE IF NOT EXISTS license_types (
    id VARCHAR(32) NOT NULL PRIMARY KEY,
    type_name VARCHAR(20) NOT NULL UNIQUE,
    sort_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS driving_schools (
    id VARCHAR(32) NOT NULL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    province VARCHAR(20) NOT NULL DEFAULT '',
    city VARCHAR(30) NOT NULL DEFAULT '',
    district VARCHAR(30) NOT NULL DEFAULT '',
    town VARCHAR(30) NOT NULL DEFAULT '',
    address_detail VARCHAR(200) NOT NULL DEFAULT '',
    longitude DECIMAL(10,7) NULL,
    latitude DECIMAL(10,7) NULL,
    cover_image VARCHAR(500) NOT NULL DEFAULT '',
    rating DECIMAL(3,1) NOT NULL DEFAULT 0.0,
    phone VARCHAR(32) NOT NULL DEFAULT '',
    description TEXT,
    status TINYINT NOT NULL DEFAULT 1,
    source VARCHAR(20) NOT NULL DEFAULT 'manual',
    poi_id VARCHAR(50) NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS school_license (
    id VARCHAR(32) NOT NULL PRIMARY KEY,
    school_id VARCHAR(32) NOT NULL,
    license_type_id VARCHAR(32) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (school_id, license_type_id)
);

CREATE TABLE IF NOT EXISTS school_images (
    id VARCHAR(32) NOT NULL PRIMARY KEY,
    school_id VARCHAR(32) NOT NULL,
    image_url VARCHAR(500) NOT NULL,
    is_cover TINYINT NOT NULL DEFAULT 0,
    sort_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Seed data: license types
MERGE INTO license_types (id, type_name, sort_order) VALUES
('lt_a1','A1',1),('lt_a2','A2',2),('lt_a3','A3',3),
('lt_b1','B1',4),('lt_b2','B2',5),
('lt_c1','C1',6),('lt_c2','C2',7),('lt_c3','C3',8),('lt_c4','C4',9),('lt_c5','C5',10),('lt_c6','C6',11),
('lt_d','D',12),('lt_e','E',13),('lt_f','F',14),
('lt_m','M',15),('lt_n','N',16),('lt_p','P',17);

-- No default administrator is created in the public schema.
-- Create the initial account through a secure deployment process.

-- ====== 系统管理：公开接口调用量与后台操作日志 ======

CREATE TABLE IF NOT EXISTS public_api_call_daily (
    id VARCHAR(32) NOT NULL PRIMARY KEY,
    statistic_date DATE NOT NULL,
    api_path VARCHAR(255) NOT NULL,
    http_method VARCHAR(10) NOT NULL,
    call_count BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (statistic_date, api_path, http_method)
);

CREATE INDEX IF NOT EXISTS idx_public_api_call_date
    ON public_api_call_daily (statistic_date);

CREATE TABLE IF NOT EXISTS operation_log (
    id VARCHAR(32) NOT NULL PRIMARY KEY,
    operator_id VARCHAR(32) NOT NULL,
    user_name VARCHAR(64) NOT NULL,
    real_name VARCHAR(64),
    action VARCHAR(64) NOT NULL,
    module_name VARCHAR(100) NOT NULL,
    request_path VARCHAR(255) NOT NULL,
    operation_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_operation_log_time
    ON operation_log (operation_time);

CREATE INDEX IF NOT EXISTS idx_operation_log_user
    ON operation_log (user_name);

CREATE TABLE IF NOT EXISTS public_page_view_daily (
    id VARCHAR(32) NOT NULL PRIMARY KEY,
    statistic_date DATE NOT NULL,
    page_key VARCHAR(64) NOT NULL,
    view_count BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (statistic_date, page_key)
);

CREATE INDEX IF NOT EXISTS idx_public_page_view_date
    ON public_page_view_daily (statistic_date);
