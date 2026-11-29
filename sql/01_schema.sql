-- =====================================================================
-- AutoInsight 汽车经销商智能分析平台 —— 表结构
-- MySQL 8.0+，InnoDB，utf8mb4
-- 约定：主键 BIGINT 自增；时间字段 created_at / updated_at；逻辑删除 deleted
-- =====================================================================
SET NAMES utf8mb4;
CREATE DATABASE IF NOT EXISTS auto_insight DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE auto_insight;

-- ---------------------------------------------------------------------
-- 一、业务数据（模拟数据，AI 查数和看板的数据源）
-- ---------------------------------------------------------------------

-- 车型维表
CREATE TABLE IF NOT EXISTS dim_vehicle_model (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '车型ID',
    model_name  VARCHAR(50)  NOT NULL COMMENT '车型名称，如 极光 E5',
    series      VARCHAR(30)  NOT NULL COMMENT '车系：星驰/远航/极光/领途',
    energy_type VARCHAR(10)  NOT NULL COMMENT '能源类型：燃油/插混/纯电',
    body_type   VARCHAR(10)  NOT NULL COMMENT '车身类型：轿车/SUV/MPV',
    msrp        DECIMAL(10,2) NOT NULL COMMENT '厂商指导价（元）',
    PRIMARY KEY (id),
    UNIQUE KEY uk_model_name (model_name)
) ENGINE=InnoDB COMMENT='车型维表';

-- 经销商维表
CREATE TABLE IF NOT EXISTS dim_dealer (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '经销商ID',
    dealer_name VARCHAR(80) NOT NULL COMMENT '经销商名称',
    region      VARCHAR(10) NOT NULL COMMENT '大区：华东/华南/华北/华中/西南/西北/东北',
    province    VARCHAR(20) NOT NULL COMMENT '省份',
    city        VARCHAR(20) NOT NULL COMMENT '城市',
    level       CHAR(1)     NOT NULL COMMENT '经销商等级：A/B/C',
    opened_date DATE        NOT NULL COMMENT '开业日期',
    PRIMARY KEY (id),
    KEY idx_region (region)
) ENGINE=InnoDB COMMENT='经销商维表';

-- 整车销售订单事实表
CREATE TABLE IF NOT EXISTS fact_vehicle_sales (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    order_no        VARCHAR(32)   NOT NULL COMMENT '销售订单号',
    dealer_id       BIGINT        NOT NULL COMMENT '经销商ID',
    model_id        BIGINT        NOT NULL COMMENT '车型ID',
    sale_date       DATE          NOT NULL COMMENT '成交日期',
    quantity        INT           NOT NULL DEFAULT 1 COMMENT '台数',
    deal_price      DECIMAL(10,2) NOT NULL COMMENT '成交单价（元）',
    discount_amount DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '优惠金额（元）',
    customer_type   VARCHAR(10)   NOT NULL COMMENT '客户类型：个人/企业',
    payment_type    VARCHAR(10)   NOT NULL COMMENT '付款方式：全款/贷款',
    created_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no),
    -- 看板/查数最常见的过滤条件是"时间范围 + 经销商"，时间放最左满足范围查询
    KEY idx_date_dealer (sale_date, dealer_id),
    -- 按车型看趋势：WHERE model_id = ? AND sale_date BETWEEN ...，等值列放前面
    KEY idx_model_date (model_id, sale_date)
) ENGINE=InnoDB COMMENT='整车销售订单';

-- 月度库存快照（每月最后一天，经销商 × 车型）
CREATE TABLE IF NOT EXISTS fact_inventory_snapshot (
    id             BIGINT NOT NULL AUTO_INCREMENT,
    snapshot_date  DATE   NOT NULL COMMENT '快照日期（月末）',
    dealer_id      BIGINT NOT NULL,
    model_id       BIGINT NOT NULL,
    stock_qty      INT    NOT NULL COMMENT '在库台数',
    in_transit_qty INT    NOT NULL COMMENT '在途台数',
    stock_age_days INT    NOT NULL COMMENT '平均库龄（天）',
    PRIMARY KEY (id),
    -- 业务唯一性 + 覆盖"某月各经销商库存"查询
    UNIQUE KEY uk_date_dealer_model (snapshot_date, dealer_id, model_id)
) ENGINE=InnoDB COMMENT='月度库存快照';

-- 售后维修工单
CREATE TABLE IF NOT EXISTS fact_service_order (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    order_no       VARCHAR(32)   NOT NULL COMMENT '工单号',
    dealer_id      BIGINT        NOT NULL COMMENT '服务站（经销商）ID',
    model_id       BIGINT        NOT NULL COMMENT '车型ID',
    vin            CHAR(17)      NOT NULL COMMENT '车架号（模拟）',
    mileage_km     INT           NOT NULL COMMENT '进站里程（公里）',
    service_type   VARCHAR(10)   NOT NULL COMMENT '类型：保养/维修/索赔',
    fault_code     VARCHAR(10)   NULL     COMMENT '故障码，如 P0300；保养为空',
    fault_category VARCHAR(10)   NOT NULL COMMENT '故障类别：发动机/三电系统/电子电气/底盘/车身/常规保养',
    labor_hours    DECIMAL(5,1)  NOT NULL COMMENT '工时',
    total_cost     DECIMAL(10,2) NOT NULL COMMENT '总费用（元）',
    status         VARCHAR(10)   NOT NULL COMMENT '状态：待派工/维修中/已完成',
    created_date   DATE          NOT NULL COMMENT '进站日期',
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_date_category (created_date, fault_category),
    KEY idx_fault_code (fault_code),
    KEY idx_vin (vin)
) ENGINE=InnoDB COMMENT='售后维修工单';

-- ---------------------------------------------------------------------
-- 二、应用数据
-- ---------------------------------------------------------------------

-- AI 会话
CREATE TABLE IF NOT EXISTS ai_conversation (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    user_id    BIGINT       NOT NULL COMMENT '用户ID',
    title      VARCHAR(100) NOT NULL COMMENT '会话标题（默认取首个问题）',
    mode       VARCHAR(10)  NOT NULL DEFAULT 'general' COMMENT 'general 通用问答 / kb 售后知识库',
    deleted    TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    -- 会话列表：WHERE user_id=? AND deleted=0 ORDER BY updated_at DESC，三列联合索引避免 filesort
    KEY idx_user_deleted_updated (user_id, deleted, updated_at)
) ENGINE=InnoDB COMMENT='AI 会话';

-- AI 消息
CREATE TABLE IF NOT EXISTS ai_message (
    id              BIGINT      NOT NULL AUTO_INCREMENT,
    conversation_id BIGINT      NOT NULL,
    role            VARCHAR(16) NOT NULL COMMENT 'user / assistant',
    content         MEDIUMTEXT  NOT NULL,
    sources         JSON        NULL COMMENT '知识库模式下引用的文档片段',
    created_at      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_conv_id (conversation_id, id)
) ENGINE=InnoDB COMMENT='AI 消息';

-- 自然语言查数日志（用于审计、统计问题热度、回放失败 SQL）
CREATE TABLE IF NOT EXISTS ai_query_log (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    user_id       BIGINT       NOT NULL,
    question      VARCHAR(500) NOT NULL,
    generated_sql TEXT         NULL,
    chart_type    VARCHAR(20)  NULL,
    row_count     INT          NULL,
    cost_ms       INT          NOT NULL COMMENT '总耗时（含模型调用）',
    success       TINYINT      NOT NULL,
    error_msg     VARCHAR(500) NULL,
    from_cache    TINYINT      NOT NULL DEFAULT 0,
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_user_created (user_id, created_at)
) ENGINE=InnoDB COMMENT='自然语言查数日志';

-- 知识库文档（文档切片向量存放在 Redis Stack，这里只存元数据）
CREATE TABLE IF NOT EXISTS kb_document (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    title       VARCHAR(200) NOT NULL,
    file_name   VARCHAR(200) NOT NULL,
    file_size   BIGINT       NOT NULL,
    chunk_count INT          NOT NULL DEFAULT 0,
    status      VARCHAR(16)  NOT NULL COMMENT 'PROCESSING / READY / FAILED',
    error_msg   VARCHAR(500) NULL,
    created_by  BIGINT       NOT NULL,
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_status (status)
) ENGINE=InnoDB COMMENT='知识库文档';
