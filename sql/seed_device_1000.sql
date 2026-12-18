-- 批量生成 1000 台演示设备（编号 SIM0001~SIM1000，避免与已有 DEV001~DEV010 冲突）
-- 导入方式：docker exec -i pos-mysql mysql -uroot -proot123456 --default-character-set=utf8mb4 position_platform < sql/seed_device_1000.sql
SET NAMES utf8mb4;

INSERT INTO device (
    device_no, device_name, imei, model, sim_no, firmware_version, mqtt_token,
    owner_id, group_id, status, last_lng, last_lat, last_report_time,
    created_at, updated_at
)
WITH RECURSIVE seq(n) AS (
    SELECT 1
    UNION ALL
    SELECT n + 1 FROM seq WHERE n < 1000
)
SELECT
    CONCAT('SIM', LPAD(n, 4, '0')),
    CONCAT(
        CASE (n - 1) % 5
            WHEN 0 THEN '华东运输车'
            WHEN 1 THEN '华南物流车'
            WHEN 2 THEN '上海配送车'
            WHEN 3 THEN '杭州冷链车'
            ELSE '广州货运车'
        END,
        LPAD(n, 4, '0')
    ),
    CONCAT('8600000000', LPAD(n, 5, '0')),
    CASE (n - 1) % 4
        WHEN 0 THEN 'GT06N'
        WHEN 1 THEN 'CV200'
        WHEN 2 THEN 'GT06'
        ELSE 'T300'
    END,
    CONCAT('14400000', LPAD(n, 6, '0')),
    CASE (n - 1) % 3
        WHEN 0 THEN 'V1.0.2'
        WHEN 1 THEN 'V1.0.5'
        ELSE 'V2.0.1'
    END,
    REPLACE(UUID(), '-', ''),
    1,
    (n - 1) % 5 + 1,
    CASE
        WHEN n % 20 BETWEEN 1 AND 13 THEN 1
        WHEN n % 20 BETWEEN 14 AND 17 THEN 0
        WHEN n % 20 IN (18, 19) THEN 2
        ELSE 3
    END,
    ROUND(
        CASE (n - 1) % 5
            WHEN 0 THEN 121.4737
            WHEN 1 THEN 113.2644
            WHEN 2 THEN 121.4737
            WHEN 3 THEN 120.1551
            ELSE 113.2644
        END + (RAND() - 0.5) * 0.6, 7),
    ROUND(
        CASE (n - 1) % 5
            WHEN 0 THEN 31.2304
            WHEN 1 THEN 23.1291
            WHEN 2 THEN 31.2304
            WHEN 3 THEN 30.2741
            ELSE 23.1291
        END + (RAND() - 0.5) * 0.6, 7),
    DATE_SUB(NOW(), INTERVAL FLOOR(RAND() * IF(n % 20 BETWEEN 1 AND 13, 1800, 604800)) SECOND),
    DATE_SUB(NOW(), INTERVAL FLOOR(RAND() * 2592000) SECOND),
    DATE_SUB(NOW(), INTERVAL FLOOR(RAND() * 2592000) SECOND)
FROM seq;

-- 同步拥有关系（与后端保存设备时的逻辑一致：owner_id 记为 relation_type=1）
INSERT INTO user_device (user_id, device_id, relation_type)
SELECT owner_id, id, 1
FROM device
WHERE device_no LIKE 'SIM%' AND owner_id IS NOT NULL AND deleted = 0;
