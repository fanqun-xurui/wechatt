-- 失物招领多图字段迁移（MySQL，可重复执行）
-- 在部署包含 FoundNotice.images 的后端前执行。

SET @column_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'found_notice'
      AND COLUMN_NAME = 'images'
);

SET @migration_sql = IF(
    @column_exists = 0,
    'ALTER TABLE found_notice ADD COLUMN images TEXT NULL COMMENT ''图片地址 JSON 数组'' AFTER photo',
    'SELECT ''found_notice.images already exists'''
);

PREPARE migration_statement FROM @migration_sql;
EXECUTE migration_statement;
DEALLOCATE PREPARE migration_statement;

-- 历史单图只在 images 为空时回填，不覆盖已有多图。
UPDATE found_notice
SET images = JSON_ARRAY(photo)
WHERE (images IS NULL OR TRIM(images) = '')
  AND photo IS NOT NULL
  AND TRIM(photo) <> '';
