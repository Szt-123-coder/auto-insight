-- =====================================================================
-- 模拟数据（全部为虚构数据，车型、经销商均为虚构名称）
-- 销售订单约 2 万条、库存快照约 3700 条、售后工单约 1 万条
-- =====================================================================
USE auto_insight;
SET NAMES utf8mb4;
SET SESSION cte_max_recursion_depth = 30000;

INSERT INTO dim_vehicle_model (model_name, series, energy_type, body_type, msrp) VALUES
('星驰 S5', '星驰', '燃油', 'SUV', 119800),
('星驰 S7', '星驰', '燃油', 'SUV', 159800),
('领途 C3', '领途', '燃油', '轿车', 89800),
('远航 L6', '远航', '插混', 'SUV', 169800),
('远航 L9', '远航', '插混', 'MPV', 259800),
('极光 E3', '极光', '纯电', '轿车', 99800),
('极光 E5', '极光', '纯电', 'SUV', 149800),
('极光 E7', '极光', '纯电', '轿车', 209800);

INSERT INTO dim_dealer (dealer_name, region, province, city, level, opened_date) VALUES
('杭州滨江骏驰店', '华东', '浙江', '杭州', 'A', '2016-05-01'),
('宁波鄞州远航店', '华东', '浙江', '宁波', 'B', '2018-09-15'),
('上海浦东星辰店', '华东', '上海', '上海', 'A', '2015-03-20'),
('苏州园区启航店', '华东', '江苏', '苏州', 'B', '2019-06-01'),
('广州天河众驰店', '华南', '广东', '广州', 'A', '2016-11-11'),
('深圳南山极光店', '华南', '广东', '深圳', 'A', '2020-08-08'),
('南宁青秀通达店', '华南', '广西', '南宁', 'C', '2021-04-18'),
('北京朝阳博远店', '华北', '北京', '北京', 'A', '2015-07-07'),
('天津河西盛达店', '华北', '天津', '天津', 'B', '2017-10-10'),
('石家庄长安华驰店', '华北', '河北', '石家庄', 'C', '2019-12-01'),
('武汉光谷领航店', '华中', '湖北', '武汉', 'A', '2017-03-03'),
('长沙岳麓瑞驰店', '华中', '湖南', '长沙', 'B', '2018-05-20'),
('郑州金水恒通店', '华中', '河南', '郑州', 'B', '2019-09-09'),
('成都高新天府店', '西南', '四川', '成都', 'A', '2016-06-06'),
('重庆渝北山城店', '西南', '重庆', '重庆', 'B', '2018-01-15'),
('昆明五华春城店', '西南', '云南', '昆明', 'C', '2021-02-02'),
('西安雁塔长风店', '西北', '陕西', '西安', 'B', '2017-08-18'),
('兰州城关陇原店', '西北', '甘肃', '兰州', 'C', '2020-10-01'),
('沈阳浑南北辰店', '东北', '辽宁', '沈阳', 'B', '2016-12-12'),
('长春净月一汽城店', '东北', '吉林', '长春', 'C', '2019-04-04'),
('哈尔滨松北冰城店', '东北', '黑龙江', '哈尔滨', 'C', '2020-07-01');

-- 伪随机数用 MD5(种子) 生成：MySQL 的 RAND(seed) 在相邻种子间相关性很强，分布会出现明显锯齿
-- 销售订单：2025-01-01 ~ 2026-10-31
-- 车型分布随时间变化：纯电车型占比逐月提升（模拟新能源渗透率上升），华东/华南经销商成交更多
INSERT INTO fact_vehicle_sales (order_no, dealer_id, model_id, sale_date, quantity, deal_price, discount_amount, customer_type, payment_type)
WITH RECURSIVE seq AS (
    SELECT 1 AS n UNION ALL SELECT n + 1 FROM seq WHERE n < 20000
), base AS (
    SELECT n,
           DATE_ADD('2025-01-01', INTERVAL FLOOR(POW((CONV(SUBSTRING(MD5(CONCAT(n,'#')),1,8),16,10)/4294967296), 0.8) * 669) DAY) AS sale_date,
           (CONV(SUBSTRING(MD5(CONCAT(n * 7,'#')),1,8),16,10)/4294967296) AS r_dealer,
           (CONV(SUBSTRING(MD5(CONCAT(n * 13,'#')),1,8),16,10)/4294967296) AS r_model,
           (CONV(SUBSTRING(MD5(CONCAT(n * 17,'#')),1,8),16,10)/4294967296) AS r_price,
           (CONV(SUBSTRING(MD5(CONCAT(n * 19,'#')),1,8),16,10)/4294967296) AS r_misc
    FROM seq
), picked AS (
    SELECT b.*,
           -- 前 6 家（华东+华南头部店）权重更高
           CASE WHEN b.r_dealer < 0.45 THEN 1 + FLOOR(b.r_dealer / 0.45 * 6)
                ELSE 7 + FLOOR((b.r_dealer - 0.45) / 0.55 * 15) END AS dealer_id,
           -- 纯电（6/7/8）概率随月份从 25% 升到 55%
           CASE WHEN b.r_model < 0.25 + 0.30 * DATEDIFF(b.sale_date, '2025-01-01') / 669
                THEN 6 + FLOOR((CONV(SUBSTRING(MD5(CONCAT(b.n * 23,'#')),1,8),16,10)/4294967296) * 3)
                ELSE 1 + FLOOR((CONV(SUBSTRING(MD5(CONCAT(b.n * 29,'#')),1,8),16,10)/4294967296) * 5) END AS model_id
    FROM base b
)
SELECT CONCAT('SO', DATE_FORMAT(p.sale_date, '%Y%m%d'), LPAD(p.n, 6, '0')),
       p.dealer_id,
       p.model_id,
       p.sale_date,
       IF(p.r_misc < 0.03, 2 + FLOOR(p.r_misc * 100) % 3, 1),
       ROUND(m.msrp * (0.88 + p.r_price * 0.10), -2),
       ROUND(m.msrp * (0.12 - p.r_price * 0.10), -2),
       IF(p.r_misc < 0.12, '企业', '个人'),
       IF((CONV(SUBSTRING(MD5(CONCAT(p.n * 31,'#')),1,8),16,10)/4294967296) < 0.58, '贷款', '全款')
FROM picked p
JOIN dim_vehicle_model m ON m.id = p.model_id;

-- 月度库存快照：每个月末，经销商 × 车型
INSERT INTO fact_inventory_snapshot (snapshot_date, dealer_id, model_id, stock_qty, in_transit_qty, stock_age_days)
WITH RECURSIVE months AS (
    SELECT LAST_DAY('2025-01-01') AS d
    UNION ALL
    SELECT LAST_DAY(DATE_ADD(d, INTERVAL 1 DAY)) FROM months WHERE d < '2026-10-01'
)
SELECT mo.d, dl.id, vm.id,
       FLOOR((CONV(SUBSTRING(MD5(CONCAT(dl.id * 1000 + vm.id * 10 + MONTH(mo.d) + YEAR(mo.d),'#')),1,8),16,10)/4294967296) * IF(dl.level = 'A', 40, IF(dl.level = 'B', 25, 12))),
       FLOOR((CONV(SUBSTRING(MD5(CONCAT(dl.id * 2000 + vm.id * 20 + MONTH(mo.d),'#')),1,8),16,10)/4294967296) * 10),
       -- 燃油车库龄偏高（模拟燃油车去库存压力）
       15 + FLOOR((CONV(SUBSTRING(MD5(CONCAT(dl.id * 3000 + vm.id + MONTH(mo.d),'#')),1,8),16,10)/4294967296) * IF(vm.energy_type = '燃油', 90, 45))
FROM months mo
CROSS JOIN dim_dealer dl
CROSS JOIN dim_vehicle_model vm;

-- 售后工单：2025-01-01 ~ 2026-10-31
INSERT INTO fact_service_order (order_no, dealer_id, model_id, vin, mileage_km, service_type, fault_code, fault_category, labor_hours, total_cost, status, created_date)
WITH RECURSIVE seq AS (
    SELECT 1 AS n UNION ALL SELECT n + 1 FROM seq WHERE n < 10000
), base AS (
    SELECT n,
           DATE_ADD('2025-01-01', INTERVAL FLOOR((CONV(SUBSTRING(MD5(CONCAT(n * 37,'#')),1,8),16,10)/4294967296) * 669) DAY) AS created_date,
           1 + FLOOR((CONV(SUBSTRING(MD5(CONCAT(n * 41,'#')),1,8),16,10)/4294967296) * 21) AS dealer_id,
           1 + FLOOR((CONV(SUBSTRING(MD5(CONCAT(n * 43,'#')),1,8),16,10)/4294967296) * 8) AS model_id,
           (CONV(SUBSTRING(MD5(CONCAT(n * 47,'#')),1,8),16,10)/4294967296) AS r_type,
           (CONV(SUBSTRING(MD5(CONCAT(n * 53,'#')),1,8),16,10)/4294967296) AS r_fault
    FROM seq
), typed AS (
    SELECT b.*,
           CASE WHEN b.r_type < 0.55 THEN '保养' WHEN b.r_type < 0.90 THEN '维修' ELSE '索赔' END AS service_type,
           -- 新能源车（4~8）故障集中在三电和电子电气，燃油车集中在发动机
           CASE
               WHEN b.r_type < 0.55 THEN 0
               WHEN b.model_id >= 4 THEN 1 + FLOOR(b.r_fault * 6)
               ELSE 4 + FLOOR(b.r_fault * 6)
           END AS fault_idx
    FROM base b
)
SELECT CONCAT('WO', DATE_FORMAT(t.created_date, '%Y%m%d'), LPAD(t.n, 6, '0')),
       t.dealer_id,
       t.model_id,
       CONCAT('LAI', UPPER(SUBSTRING(MD5(t.n), 1, 8)), LPAD(t.n % 1000000, 6, '0')),
       5000 + FLOOR((CONV(SUBSTRING(MD5(CONCAT(t.n * 59,'#')),1,8),16,10)/4294967296) * 115000),
       t.service_type,
       ELT(t.fault_idx + 1, NULL, 'P0A80', 'P1E00', 'U0100', 'B1318', 'C0035', 'P0300', 'P0171', 'P0420', 'U0100', 'B1318'),
       ELT(t.fault_idx + 1, '常规保养', '三电系统', '三电系统', '电子电气', '电子电气', '底盘', '发动机', '发动机', '发动机', '电子电气', '电子电气'),
       IF(t.service_type = '保养', 1.0 + FLOOR((CONV(SUBSTRING(MD5(CONCAT(t.n * 61,'#')),1,8),16,10)/4294967296) * 3) * 0.5, 1.5 + FLOOR((CONV(SUBSTRING(MD5(CONCAT(t.n * 61,'#')),1,8),16,10)/4294967296) * 12) * 0.5),
       IF(t.service_type = '保养', 400 + FLOOR((CONV(SUBSTRING(MD5(CONCAT(t.n * 67,'#')),1,8),16,10)/4294967296) * 1200), IF(t.service_type = '索赔', 0, 800 + FLOOR((CONV(SUBSTRING(MD5(CONCAT(t.n * 67,'#')),1,8),16,10)/4294967296) * 9000))),
       CASE WHEN t.created_date < '2026-10-20' THEN '已完成'
            WHEN (CONV(SUBSTRING(MD5(CONCAT(t.n * 71,'#')),1,8),16,10)/4294967296) < 0.5 THEN '维修中' ELSE '待派工' END,
       t.created_date
FROM typed t;
