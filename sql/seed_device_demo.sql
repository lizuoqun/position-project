-- 设备分组与设备演示数据
-- 可在空库上直接执行；重复执行请先清理 device / device_group / user_device
SET NAMES utf8mb4;

-- 分组：两级结构（华东车队 -> 上海分公司、杭州分公司；华南车队 -> 广州分公司）
INSERT INTO device_group (id, group_name, owner_id, parent_id, sort, created_at, updated_at) VALUES
(1, '华东车队',   1, 0, 1, NOW(), NOW()),
(2, '华南车队',   1, 0, 2, NOW(), NOW()),
(3, '上海分公司', 1, 1, 1, NOW(), NOW()),
(4, '杭州分公司', 1, 1, 2, NOW(), NOW()),
(5, '广州分公司', 1, 2, 1, NOW(), NOW());

-- 设备：状态 0离线 1在线 2故障 3停用；经纬度为 WGS84
INSERT INTO device
(device_no, device_name, imei, model, sim_no, firmware_version, mqtt_token, owner_id, group_id, status, last_lng, last_lat, last_report_time, deleted, created_at, updated_at)
VALUES
('DEV001', '沪A运输车01', '861234567890001', 'GT06N', '1440000000001', 'V1.2.0', '3f9a2b7c4d8e1f5062738490abcdef01', 1, 3, 1, 121.4737000, 31.2304000, NOW(), 0, NOW(), NOW()),
('DEV002', '沪A运输车02', '861234567890002', 'GT06N', '1440000000002', 'V1.2.0', '3f9a2b7c4d8e1f5062738490abcdef02', 1, 3, 1, 121.4800000, 31.2400000, NOW(), 0, NOW(), NOW()),
('DEV003', '杭州冷链01',   '861234567890003', 'CV200', '1440000000003', 'V2.0.1', '3f9a2b7c4d8e1f5062738490abcdef03', 1, 4, 0, 120.1551000, 30.2741000, NULL, 0, NOW(), NOW()),
('DEV004', '杭州冷链02',   '861234567890004', 'CV200', '1440000000004', 'V2.0.1', '3f9a2b7c4d8e1f5062738490abcdef04', 1, 4, 2, 120.1600000, 30.2800000, DATE_SUB(NOW(), INTERVAL 2 HOUR), 0, NOW(), NOW()),
('DEV005', '广州配送01',   '861234567890005', 'GT06N', '1440000000005', 'V1.2.0', '3f9a2b7c4d8e1f5062738490abcdef05', 1, 5, 1, 113.2644000, 23.1291000, NOW(), 0, NOW(), NOW()),
('DEV006', '广州配送02',   '861234567890006', 'GT06N', '1440000000006', 'V1.2.0', '3f9a2b7c4d8e1f5062738490abcdef06', 1, 5, 3, 113.2700000, 23.1350000, NULL, 0, NOW(), NOW()),
('DEV007', '苏州转运车',   '861234567890007', 'GT06',  '1440000000007', 'V1.1.5', '3f9a2b7c4d8e1f5062738490abcdef07', 1, 1, 1, 120.5853000, 31.2989000, NOW(), 0, NOW(), NOW()),
('DEV008', '深圳快运车',   '861234567890008', 'GT06',  '1440000000008', 'V1.1.5', '3f9a2b7c4d8e1f5062738490abcdef08', 1, 2, 1, 114.0579000, 22.5431000, NOW(), 0, NOW(), NOW()),
('DEV009', '备用设备A',    '861234567890009', NULL,   NULL,           NULL,     '3f9a2b7c4d8e1f5062738490abcdef09', 1, NULL, 3, NULL, NULL, NULL, 0, NOW(), NOW()),
('DEV010', '应急指挥车',   '861234567890010', 'GT06N', NULL,           'V1.2.0', '3f9a2b7c4d8e1f5062738490abcdef10', 1, NULL, 0, NULL, NULL, NULL, 0, NOW(), NOW());

-- 按 owner_id 自动同步“拥有”关系，保持与后端 service 逻辑一致
INSERT INTO user_device (user_id, device_id, relation_type, created_at)
SELECT owner_id, id, 1, NOW() FROM device WHERE owner_id IS NOT NULL;
