-- Run this once against the production MySQL database before deploying the new backend.
-- It creates data required by “系统管理 > 接口调用量 / 操作日志”.

CREATE TABLE IF NOT EXISTS public_api_call_daily (
    id VARCHAR(32) NOT NULL PRIMARY KEY,
    statistic_date DATE NOT NULL,
    api_path VARCHAR(255) NOT NULL,
    http_method VARCHAR(10) NOT NULL,
    call_count BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    UNIQUE KEY uk_public_api_call_daily (statistic_date, api_path, http_method),
    KEY idx_public_api_call_date (statistic_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS operation_log (
    id VARCHAR(32) NOT NULL PRIMARY KEY,
    operator_id VARCHAR(32) NOT NULL,
    user_name VARCHAR(64) NOT NULL,
    real_name VARCHAR(64) NULL,
    action VARCHAR(64) NOT NULL,
    module_name VARCHAR(100) NOT NULL,
    request_path VARCHAR(255) NOT NULL,
    operation_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    KEY idx_operation_log_time (operation_time),
    KEY idx_operation_log_user (user_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS public_page_view_daily (
    id VARCHAR(32) NOT NULL PRIMARY KEY,
    statistic_date DATE NOT NULL,
    page_key VARCHAR(64) NOT NULL,
    view_count BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    UNIQUE KEY uk_public_page_view_daily (statistic_date, page_key),
    KEY idx_public_page_view_date (statistic_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
