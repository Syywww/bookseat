-- ============================================================
-- 场馆座位预约与并发锁座系统  建表脚本 v0.1
-- 数据库：MySQL 8.0  字符集：utf8mb4
-- 说明：初版结构，后续按模块开发进度微调
-- ============================================================

CREATE DATABASE IF NOT EXISTS seat_reserve
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_general_ci;

USE seat_reserve;

-- ------------------------------------------------------------
-- 1. 用户
-- ------------------------------------------------------------
CREATE TABLE sys_user (
    id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    username     VARCHAR(50)     NOT NULL COMMENT '登录名',
    password     VARCHAR(100)    NOT NULL COMMENT 'BCrypt 加密后',
    nickname     VARCHAR(50)     DEFAULT NULL,
    phone        VARCHAR(20)     DEFAULT NULL,
    credit_score INT             NOT NULL DEFAULT 100 COMMENT '信用分，爽约扣分',
    status       TINYINT         NOT NULL DEFAULT 1 COMMENT '1 正常 0 禁用',
    created_at   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username)
) ENGINE = InnoDB COMMENT ='用户';

-- ------------------------------------------------------------
-- 2. 角色
-- ------------------------------------------------------------
CREATE TABLE sys_role (
    id   BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    code VARCHAR(30)     NOT NULL COMMENT 'USER / VENUE_ADMIN / PLATFORM_ADMIN',
    name VARCHAR(50)     NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_code (code)
) ENGINE = InnoDB COMMENT ='角色';

-- ------------------------------------------------------------
-- 3. 用户角色关联
-- ------------------------------------------------------------
CREATE TABLE sys_user_role (
    user_id BIGINT UNSIGNED NOT NULL,
    role_id BIGINT UNSIGNED NOT NULL,
    PRIMARY KEY (user_id, role_id)
) ENGINE = InnoDB COMMENT ='用户角色关联';

-- ------------------------------------------------------------
-- 4. 场馆
-- ------------------------------------------------------------
CREATE TABLE venue (
    id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    name       VARCHAR(100)    NOT NULL,
    address    VARCHAR(200)    DEFAULT NULL,
    open_time  TIME            NOT NULL DEFAULT '08:00:00',
    close_time TIME            NOT NULL DEFAULT '22:00:00',
    status     TINYINT         NOT NULL DEFAULT 1 COMMENT '1 开放 0 停用',
    created_at DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) ENGINE = InnoDB COMMENT ='场馆';

-- ------------------------------------------------------------
-- 5. 区域
-- ------------------------------------------------------------
CREATE TABLE area (
    id        BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    venue_id  BIGINT UNSIGNED NOT NULL,
    name      VARCHAR(50)     NOT NULL COMMENT '如：三楼自习区',
    row_count INT             NOT NULL DEFAULT 0 COMMENT '座位图行数',
    col_count INT             NOT NULL DEFAULT 0 COMMENT '座位图列数',
    PRIMARY KEY (id),
    KEY idx_venue (venue_id)
) ENGINE = InnoDB COMMENT ='区域';

-- ------------------------------------------------------------
-- 6. 座位
-- ------------------------------------------------------------
CREATE TABLE seat (
    id      BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    area_id BIGINT UNSIGNED NOT NULL,
    seat_no VARCHAR(20)     NOT NULL COMMENT '如 A12',
    row_idx INT             NOT NULL DEFAULT 0 COMMENT '行号，从 1 开始',
    col_idx INT             NOT NULL DEFAULT 0 COMMENT '列号，从 1 开始',
    type    TINYINT         NOT NULL DEFAULT 1 COMMENT '1 普通 2 靠窗 3 电源位',
    status  TINYINT         NOT NULL DEFAULT 1 COMMENT '1 可用 0 停用',
    PRIMARY KEY (id),
    UNIQUE KEY uk_area_seat_no (area_id, seat_no),
    KEY idx_area (area_id)
) ENGINE = InnoDB COMMENT ='座位';

-- ------------------------------------------------------------
-- 7. 时段（按天 + 30 分钟切片预生成）
-- ------------------------------------------------------------
CREATE TABLE time_slot (
    id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    venue_id   BIGINT UNSIGNED NOT NULL,
    slot_date  DATE            NOT NULL,
    start_time TIME            NOT NULL,
    end_time   TIME            NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_venue_date_start (venue_id, slot_date, start_time)
) ENGINE = InnoDB COMMENT ='时段切片';

-- ------------------------------------------------------------
-- 8. 座位时段状态（核心表：唯一索引保证不重座）
-- ------------------------------------------------------------
CREATE TABLE seat_slot (
    id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    seat_id    BIGINT UNSIGNED NOT NULL,
    slot_id    BIGINT UNSIGNED NOT NULL,
    status     VARCHAR(20)     NOT NULL DEFAULT 'AVAILABLE'
        COMMENT 'AVAILABLE / HELD / RESERVED / CHECKED_IN',
    order_id   BIGINT UNSIGNED DEFAULT NULL,
    version    INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    updated_at DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_seat_slot (seat_id, slot_id),
    KEY idx_order (order_id),
    KEY idx_status (status)
) ENGINE = InnoDB COMMENT ='座位时段占用状态，唯一索引是防重座的最后防线';

-- ------------------------------------------------------------
-- 9. 预约订单
-- ------------------------------------------------------------
CREATE TABLE reservation_order (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    order_no    VARCHAR(32)     NOT NULL,
    request_id  VARCHAR(64)     NOT NULL COMMENT '客户端请求号，用于幂等',
    user_id     BIGINT UNSIGNED NOT NULL,
    venue_id    BIGINT UNSIGNED NOT NULL,
    total_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    status      VARCHAR(20)     NOT NULL DEFAULT 'CREATED'
        COMMENT 'CREATED / PAID / CHECKED_IN / COMPLETED / CANCELLED / TIMEOUT',
    expire_at   DATETIME        NOT NULL COMMENT '支付截止时间',
    paid_at     DATETIME        DEFAULT NULL,
    created_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no),
    UNIQUE KEY uk_request_id (request_id),
    KEY idx_user (user_id),
    KEY idx_status_expire (status, expire_at)
) ENGINE = InnoDB COMMENT ='预约订单';

-- ------------------------------------------------------------
-- 10. 订单明细
-- ------------------------------------------------------------
CREATE TABLE order_item (
    id       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    order_id BIGINT UNSIGNED NOT NULL,
    seat_id  BIGINT UNSIGNED NOT NULL,
    slot_id  BIGINT UNSIGNED NOT NULL,
    price    DECIMAL(10, 2)  NOT NULL DEFAULT 0.00,
    PRIMARY KEY (id),
    KEY idx_order (order_id),
    KEY idx_seat_slot (seat_id, slot_id)
) ENGINE = InnoDB COMMENT ='订单明细';

-- ------------------------------------------------------------
-- 11. 支付记录（模拟支付）
-- ------------------------------------------------------------
CREATE TABLE payment_record (
    id             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    order_id       BIGINT UNSIGNED NOT NULL,
    amount         DECIMAL(10, 2)  NOT NULL,
    pay_type       VARCHAR(20)     NOT NULL DEFAULT 'MOCK' COMMENT 'MOCK / REFUND',
    status         VARCHAR(20)     NOT NULL DEFAULT 'SUCCESS',
    transaction_no VARCHAR(64)     DEFAULT NULL,
    paid_at        DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_order (order_id)
) ENGINE = InnoDB COMMENT ='支付记录';

-- ------------------------------------------------------------
-- 12. 核销记录
-- ------------------------------------------------------------
CREATE TABLE checkin_record (
    id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    order_id     BIGINT UNSIGNED NOT NULL,
    user_id      BIGINT UNSIGNED NOT NULL,
    checkin_code VARCHAR(64)     NOT NULL COMMENT '一次性取座码',
    checked_at   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_order (order_id),
    KEY idx_user (user_id)
) ENGINE = InnoDB COMMENT ='核销记录';

-- ------------------------------------------------------------
-- 13. 候补队列
-- ------------------------------------------------------------
CREATE TABLE waitlist_entry (
    id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id    BIGINT UNSIGNED NOT NULL,
    seat_id    BIGINT UNSIGNED NOT NULL,
    slot_id    BIGINT UNSIGNED NOT NULL,
    status     VARCHAR(20)     NOT NULL DEFAULT 'WAITING'
        COMMENT 'WAITING / OFFERED / CONFIRMED / EXPIRED / CANCELLED',
    enqueue_at DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expire_at  DATETIME        DEFAULT NULL COMMENT '补位后支付截止时间',
    PRIMARY KEY (id),
    KEY idx_queue (seat_id, slot_id, status, enqueue_at),
    KEY idx_user (user_id)
) ENGINE = InnoDB COMMENT ='候补队列';

-- ------------------------------------------------------------
-- 14. 信用流水
-- ------------------------------------------------------------
CREATE TABLE credit_record (
    id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id      BIGINT UNSIGNED NOT NULL,
    change_value INT             NOT NULL COMMENT '正数加分，负数扣分',
    reason       VARCHAR(100)    NOT NULL,
    biz_id       BIGINT UNSIGNED DEFAULT NULL COMMENT '关联订单或预约',
    created_at   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_user (user_id)
) ENGINE = InnoDB COMMENT ='信用变更流水';

-- ------------------------------------------------------------
-- 15. 通知
-- ------------------------------------------------------------
CREATE TABLE notification (
    id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id    BIGINT UNSIGNED NOT NULL,
    title      VARCHAR(100)    NOT NULL,
    content    VARCHAR(500)    DEFAULT NULL,
    type       VARCHAR(30)     NOT NULL COMMENT 'RESERVE / WAITLIST / CHECKIN / VIOLATION',
    is_read    TINYINT         NOT NULL DEFAULT 0,
    created_at DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_user_read (user_id, is_read)
) ENGINE = InnoDB COMMENT ='通知';

-- ------------------------------------------------------------
-- 16. 操作日志
-- ------------------------------------------------------------
CREATE TABLE operation_log (
    id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id    BIGINT UNSIGNED DEFAULT NULL,
    module     VARCHAR(50)     NOT NULL,
    action     VARCHAR(50)     NOT NULL,
    detail     VARCHAR(500)    DEFAULT NULL,
    ip         VARCHAR(50)     DEFAULT NULL,
    created_at DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_user_time (user_id, created_at)
) ENGINE = InnoDB COMMENT ='操作日志';

-- ------------------------------------------------------------
-- 17. 系统配置
-- ------------------------------------------------------------
CREATE TABLE system_config (
    id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    config_key   VARCHAR(100)    NOT NULL,
    config_value VARCHAR(500)    NOT NULL,
    remark       VARCHAR(200)    DEFAULT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_key (config_key)
) ENGINE = InnoDB COMMENT ='系统配置';

-- ------------------------------------------------------------
-- 18. 日统计
-- ------------------------------------------------------------
CREATE TABLE statistics_daily (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    stat_date   DATE            NOT NULL,
    venue_id    BIGINT UNSIGNED NOT NULL,
    seat_total  INT             NOT NULL DEFAULT 0,
    seat_used   INT             NOT NULL DEFAULT 0,
    order_count INT             NOT NULL DEFAULT 0,
    cancel_count INT            NOT NULL DEFAULT 0,
    no_show_count INT           NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_date_venue (stat_date, venue_id)
) ENGINE = InnoDB COMMENT ='日统计';
