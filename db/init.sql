-- =============================================================
-- 光屿电影购票系统（GUANGYU CINEMA）—— 初始化脚本
-- 作用：建库建表 + 基础数据（管理员账号、电影分类）
-- 执行：mysql -uroot -p < init.sql
-- =============================================================
CREATE DATABASE IF NOT EXISTS `gy_cinema` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE `gy_cinema`;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- 1. 用户表
-- ----------------------------
DROP TABLE IF EXISTS `gy_user`;
CREATE TABLE `gy_user` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username`    VARCHAR(50)  NOT NULL COMMENT '用户名',
  `password`    VARCHAR(100) NOT NULL COMMENT '密码（BCrypt 加密）',
  `nickname`    VARCHAR(50)  DEFAULT '' COMMENT '昵称',
  `phone`       VARCHAR(20)  DEFAULT '' COMMENT '手机号',
  `email`       VARCHAR(100) DEFAULT '' COMMENT '邮箱',
  `avatar`      VARCHAR(255) DEFAULT '' COMMENT '头像地址',
  `role`        VARCHAR(20)  NOT NULL DEFAULT 'USER' COMMENT '角色：USER-普通用户 ADMIN-管理员',
  `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1-正常 0-禁用',
  `create_time` DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- ----------------------------
-- 2. 电影分类表
-- ----------------------------
DROP TABLE IF EXISTS `gy_category`;
CREATE TABLE `gy_category` (
  `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name`        VARCHAR(50) NOT NULL COMMENT '分类名称',
  `sort`        INT         NOT NULL DEFAULT 0 COMMENT '排序（升序）',
  `create_time` DATETIME    DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME    DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='电影分类表';

-- ----------------------------
-- 3. 电影表
-- ----------------------------
DROP TABLE IF EXISTS `gy_movie`;
CREATE TABLE `gy_movie` (
  `id`             BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  `title`          VARCHAR(100)  NOT NULL COMMENT '电影名称',
  `original_title` VARCHAR(150)  DEFAULT '' COMMENT '外文名/副标题',
  `director`       VARCHAR(100)  DEFAULT '' COMMENT '导演',
  `actors`         VARCHAR(500)  DEFAULT '' COMMENT '主演（逗号分隔）',
  `category`       VARCHAR(255)  DEFAULT '' COMMENT '分类（逗号分隔，存储分类名称）',
  `duration`       INT           NOT NULL DEFAULT 0 COMMENT '片长（分钟）',
  `language`       VARCHAR(50)   DEFAULT '' COMMENT '语言',
  `region`         VARCHAR(50)   DEFAULT '' COMMENT '地区',
  `release_date`   DATE          DEFAULT NULL COMMENT '上映日期',
  `score`          DECIMAL(3,1)  NOT NULL DEFAULT 0.0 COMMENT '评分（0-10）',
  `heat`           INT           NOT NULL DEFAULT 0 COMMENT '热度值',
  `poster`         VARCHAR(255)  DEFAULT '' COMMENT '海报地址',
  `description`    TEXT          COMMENT '剧情简介',
  `status`         TINYINT       NOT NULL DEFAULT 1 COMMENT '状态：1-正在上映 0-即将上映',
  `is_deleted`     TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删 1-已删',
  `create_time`    DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`    DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_status` (`status`),
  KEY `idx_score` (`score`),
  KEY `idx_heat` (`heat`),
  KEY `idx_release_date` (`release_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='电影表';

-- ----------------------------
-- 4. 城市表
-- ----------------------------
DROP TABLE IF EXISTS `gy_city`;
CREATE TABLE `gy_city` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `code`          VARCHAR(40)  NOT NULL COMMENT '城市编码，如 zhengzhou',
  `name`          VARCHAR(40)  NOT NULL COMMENT '城市名称',
  `initial`       CHAR(1)      NOT NULL DEFAULT 'S' COMMENT '拼音首字母（城市选择器分组）',
  `sort`          INT          NOT NULL DEFAULT 0 COMMENT '排序（升序）',
  `create_time`   DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`   DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_city_code` (`code`),
  KEY `idx_city_sort` (`sort`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='城市表';

-- ----------------------------
-- 5. 影院门店表（城市 / 行政区 / 商圈 / 地址）
-- ----------------------------
DROP TABLE IF EXISTS `gy_venue`;
CREATE TABLE `gy_venue` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name`          VARCHAR(80)  NOT NULL COMMENT '门店名称',
  `city_code`     VARCHAR(40)  NOT NULL COMMENT '城市编码',
  `city_name`     VARCHAR(40)  NOT NULL COMMENT '城市名称',
  `city_initial`  CHAR(1)      NOT NULL DEFAULT 'S' COMMENT '城市拼音首字母（城市选择器分组）',
  `district`      VARCHAR(40)  NOT NULL COMMENT '行政区',
  `business_area` VARCHAR(40)  DEFAULT '' COMMENT '商圈',
  `address`       VARCHAR(200) NOT NULL COMMENT '详细地址',
  `subway`        VARCHAR(120) DEFAULT '' COMMENT '地铁/交通指引',
  `phone`         VARCHAR(30)  DEFAULT '' COMMENT '联系电话',
  `open_hours`    VARCHAR(40)  DEFAULT '10:00-24:00' COMMENT '营业时间',
  `tags`          VARCHAR(255) DEFAULT '' COMMENT '设施标签（逗号分隔）',
  `sort`          INT          NOT NULL DEFAULT 0 COMMENT '排序（升序）',
  `status`        TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1-营业 0-停业',
  `create_time`   DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`   DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_city` (`city_code`, `district`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='影院门店表（城市/行政区/商圈/地址）';

-- ----------------------------
-- 6. 影厅表
-- ----------------------------
DROP TABLE IF EXISTS `gy_hall`;
CREATE TABLE `gy_hall` (
  `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  `venue_id`    BIGINT      NOT NULL DEFAULT 1 COMMENT '所属门店ID（gy_venue.id）',
  `name`        VARCHAR(50) NOT NULL COMMENT '影厅名称',
  `type`        VARCHAR(30) NOT NULL DEFAULT '普通厅' COMMENT '影厅类型：IMAX / 4DX / 普通厅 等',
  `row_count`   INT         NOT NULL DEFAULT 0 COMMENT '行数',
  `col_count`   INT         NOT NULL DEFAULT 0 COMMENT '列数',
  `status`      TINYINT     NOT NULL DEFAULT 1 COMMENT '状态：1-正常 0-停用',
  `create_time` DATETIME    DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME    DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_venue` (`venue_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='影厅表';

-- ----------------------------
-- 7. 座位模板表（影厅座位配置）
-- ----------------------------
DROP TABLE IF EXISTS `gy_seat`;
CREATE TABLE `gy_seat` (
  `id`          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
  `hall_id`     BIGINT   NOT NULL COMMENT '影厅ID',
  `row_num`     INT      NOT NULL COMMENT '行号（从 1 开始）',
  `col_num`     INT      NOT NULL COMMENT '列号（从 1 开始）',
  `seat_type`   TINYINT  NOT NULL DEFAULT 1 COMMENT '座位类型：1-普通 2-情侣 3-VIP 0-不可用（通道）',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_hall_seat` (`hall_id`, `row_num`, `col_num`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='座位模板表';

-- ----------------------------
-- 8. 排片表（场次）
-- ----------------------------
DROP TABLE IF EXISTS `gy_schedule`;
CREATE TABLE `gy_schedule` (
  `id`          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  `movie_id`    BIGINT        NOT NULL COMMENT '电影ID',
  `hall_id`     BIGINT        NOT NULL COMMENT '影厅ID',
  `start_time`  DATETIME      NOT NULL COMMENT '开场时间',
  `end_time`    DATETIME      NOT NULL COMMENT '散场时间（含清场间隔）',
  `version`     VARCHAR(20)   NOT NULL DEFAULT '普通' COMMENT '放映版本：普通 / IMAX / 3D / 4DX',
  `price`       DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '票价（元）',
  `status`      TINYINT       NOT NULL DEFAULT 1 COMMENT '状态：1-可售 0-已取消 2-已结束',
  `create_time` DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_movie` (`movie_id`),
  KEY `idx_hall` (`hall_id`),
  KEY `idx_start_time` (`start_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='排片表';

-- ----------------------------
-- 9. 场次座位表
-- ----------------------------
DROP TABLE IF EXISTS `gy_schedule_seat`;
CREATE TABLE `gy_schedule_seat` (
  `id`          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
  `schedule_id` BIGINT   NOT NULL COMMENT '排片ID',
  `row_num`     INT      NOT NULL COMMENT '行号',
  `col_num`     INT      NOT NULL COMMENT '列号',
  `seat_type`   TINYINT  NOT NULL DEFAULT 1 COMMENT '座位类型：1-普通 2-情侣 3-VIP',
  `status`      TINYINT  NOT NULL DEFAULT 0 COMMENT '状态：0-可售 1-锁定 2-已售',
  `version`     INT      NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_schedule_seat` (`schedule_id`, `row_num`, `col_num`),
  KEY `idx_schedule_status` (`schedule_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='场次座位表';

-- ----------------------------
-- 10. 订单表
-- ----------------------------
DROP TABLE IF EXISTS `gy_orders`;
CREATE TABLE `gy_orders` (
  `id`           BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_no`     VARCHAR(32)   NOT NULL COMMENT '订单号',
  `user_id`      BIGINT        NOT NULL COMMENT '用户ID',
  `schedule_id`  BIGINT        NOT NULL COMMENT '排片ID',
  `movie_id`     BIGINT        NOT NULL COMMENT '电影ID',
  `hall_id`      BIGINT        NOT NULL COMMENT '影厅ID',
  `seat_info`    VARCHAR(255)  DEFAULT '' COMMENT '座位描述，如：C排7座、C排6座',
  `ticket_count` INT           NOT NULL DEFAULT 0 COMMENT '票数',
  `total_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '订单总金额',
  `status`       TINYINT       NOT NULL DEFAULT 0 COMMENT '状态：0-待支付 1-已支付 2-已退票 3-已完成 4-已取消',
  `pay_method`   VARCHAR(20)   DEFAULT NULL COMMENT '支付方式：ALIPAY / WECHAT',
  `pay_time`     DATETIME      DEFAULT NULL COMMENT '支付时间',
  `refund_time`  DATETIME      DEFAULT NULL COMMENT '退票时间',
  `expire_time`  DATETIME      DEFAULT NULL COMMENT '支付截止时间',
  `create_time`  DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`  DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_user` (`user_id`),
  KEY `idx_schedule` (`schedule_id`),
  KEY `idx_status_create` (`status`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表';

-- ----------------------------
-- 11. 订单座位表
-- ----------------------------
DROP TABLE IF EXISTS `gy_order_seat`;
CREATE TABLE `gy_order_seat` (
  `id`                BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id`          BIGINT      NOT NULL COMMENT '订单ID',
  `schedule_seat_id`  BIGINT      NOT NULL COMMENT '场次座位ID',
  `row_num`           INT         NOT NULL COMMENT '行号',
  `col_num`           INT         NOT NULL COMMENT '列号',
  `seat_label`        VARCHAR(20) NOT NULL COMMENT '座位标签，如：C排7座',
  `seat_type`         TINYINT     NOT NULL DEFAULT 1 COMMENT '座位类型：1 普通 2 情侣 3 VIP',
  `price`             DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '该座位实际单价（含分区与座位类型）',
  `zone`              VARCHAR(10) DEFAULT 'middle' COMMENT '价格分区：front / middle / back',
  `create_time`       DATETIME    DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_seat` (`order_id`, `schedule_seat_id`),
  KEY `idx_order` (`order_id`),
  KEY `idx_schedule_seat` (`schedule_seat_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单座位表';

-- ----------------------------
-- 12. 支付记录表
-- ----------------------------
DROP TABLE IF EXISTS `gy_payment`;
CREATE TABLE `gy_payment` (
  `id`          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id`    BIGINT        NOT NULL COMMENT '订单ID',
  `payment_no`  VARCHAR(40)   NOT NULL COMMENT '支付流水号',
  `method`      VARCHAR(20)   NOT NULL COMMENT '支付方式：ALIPAY / WECHAT',
  `amount`      DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '支付金额',
  `status`      TINYINT       NOT NULL DEFAULT 1 COMMENT '状态：0-待支付 1-已支付 2-已退款',
  `pay_time`    DATETIME      DEFAULT NULL COMMENT '支付时间',
  `refund_time` DATETIME      DEFAULT NULL COMMENT '退款时间',
  `create_time` DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_payment_no` (`payment_no`),
  KEY `idx_order` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付记录表';

-- ----------------------------
-- 13. 评论表
-- ----------------------------
DROP TABLE IF EXISTS `gy_comment`;
CREATE TABLE `gy_comment` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`     BIGINT       NOT NULL COMMENT '用户ID',
  `movie_id`    BIGINT       NOT NULL COMMENT '电影ID',
  `order_id`    BIGINT       DEFAULT NULL COMMENT '关联订单ID（购票观影后评价时关联；仅标记看过可为空）',
  `rating`      DECIMAL(3,1) NOT NULL DEFAULT 10.0 COMMENT '评分（0-10）',
  `content`     VARCHAR(500) NOT NULL DEFAULT '' COMMENT '评论内容',
  `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1-显示 0-隐藏',
  `is_deleted`  TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删 1-已删',
  `create_time` DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_movie` (`user_id`, `movie_id`),
  KEY `idx_movie` (`movie_id`),
  KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评论表';

-- ----------------------------
-- 14. 影片标记表：想看 / 看过（光屿电影自有功能）
-- ----------------------------
DROP TABLE IF EXISTS `gy_watchlist`;
CREATE TABLE `gy_watchlist` (
  `id`          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`     BIGINT   NOT NULL COMMENT '用户ID',
  `movie_id`    BIGINT   NOT NULL COMMENT '影片ID',
  `mark_type`   TINYINT  NOT NULL DEFAULT 1 COMMENT '标记类型：1 想看 2 看过',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '标记时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_movie` (`user_id`, `movie_id`),
  KEY `idx_movie` (`movie_id`),
  KEY `idx_movie_type` (`movie_id`, `mark_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='影片标记表：想看 / 看过（光屿电影自有功能）';

-- ----------------------------
-- 15. 后台操作日志表（光屿电影自有功能）
-- ----------------------------
DROP TABLE IF EXISTS `gy_audit_log`;
CREATE TABLE `gy_audit_log` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `operator_id`   BIGINT       DEFAULT NULL COMMENT '操作人ID',
  `operator_name` VARCHAR(50)  DEFAULT '' COMMENT '操作人名称快照',
  `module`        VARCHAR(30)  NOT NULL COMMENT '模块',
  `action`        VARCHAR(30)  NOT NULL COMMENT '动作',
  `target_id`     VARCHAR(64)  DEFAULT '' COMMENT '对象标识',
  `detail`        VARCHAR(500) DEFAULT '' COMMENT '操作摘要（不含敏感信息）',
  `ip`            VARCHAR(45)  DEFAULT '' COMMENT '请求IP',
  `create_time`   DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  PRIMARY KEY (`id`),
  KEY `idx_create_time` (`create_time`),
  KEY `idx_module` (`module`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='后台操作日志表（光屿电影自有功能）';

-- ----------------------------
-- 16. 电子票表（出票 / 二维码 / 闸机核验）
-- ----------------------------
DROP TABLE IF EXISTS `gy_ticket`;
CREATE TABLE `gy_ticket` (
  `id`             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `ticket_no`      VARCHAR(40)  NOT NULL COMMENT '票号',
  `order_id`       BIGINT       NOT NULL COMMENT '订单ID（一单一票）',
  `order_no`       VARCHAR(32)  NOT NULL COMMENT '订单号（冗余，便于扫码展示）',
  `user_id`        BIGINT       NOT NULL COMMENT '用户ID',
  `schedule_id`    BIGINT       NOT NULL COMMENT '排片ID',
  `movie_id`       BIGINT       NOT NULL COMMENT '电影ID',
  `hall_id`        BIGINT       NOT NULL COMMENT '影厅ID',
  `seat_info`      VARCHAR(255) DEFAULT '' COMMENT '座位描述',
  `seat_count`     INT          NOT NULL DEFAULT 0 COMMENT '座位数',
  `amount`         DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '票面金额',
  `qr_token`       VARCHAR(64)  NOT NULL COMMENT '二维码令牌（闸机核验用）',
  `status`         TINYINT      NOT NULL DEFAULT 0 COMMENT '状态：0 未核验 1 已核验 2 已作废',
  `check_time`     DATETIME     DEFAULT NULL COMMENT '核验时间',
  `check_operator` BIGINT       DEFAULT NULL COMMENT '核验操作人',
  `create_time`    DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '出票时间',
  `update_time`    DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ticket_no` (`ticket_no`),
  UNIQUE KEY `uk_ticket_order` (`order_id`),
  UNIQUE KEY `uk_ticket_token` (`qr_token`),
  KEY `idx_ticket_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='电子票表（出票/二维码/闸机核验）';

-- ----------------------------
-- 17. 价格策略表（分区与特殊座位加价，单行配置）
-- ----------------------------
DROP TABLE IF EXISTS `gy_price_config`;
CREATE TABLE `gy_price_config` (
  `id`             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name`           VARCHAR(40)  NOT NULL DEFAULT '默认价格策略' COMMENT '策略名称',
  `front_ratio`    DECIMAL(5,2) NOT NULL DEFAULT 0.90 COMMENT '前排价格系数',
  `middle_ratio`   DECIMAL(5,2) NOT NULL DEFAULT 1.00 COMMENT '中排价格系数',
  `back_ratio`     DECIMAL(5,2) NOT NULL DEFAULT 0.90 COMMENT '后排价格系数',
  `couple_ratio`   DECIMAL(5,2) NOT NULL DEFAULT 1.20 COMMENT '情侣座价格系数',
  `vip_ratio`      DECIMAL(5,2) NOT NULL DEFAULT 1.30 COMMENT 'VIP 座价格系数',
  `front_percent`  DECIMAL(5,2) NOT NULL DEFAULT 25.00 COMMENT '前排占影厅行数百分比',
  `back_percent`   DECIMAL(5,2) NOT NULL DEFAULT 25.00 COMMENT '后排占影厅行数百分比',
  `enabled`        TINYINT      NOT NULL DEFAULT 1 COMMENT '是否启用：1 启用 0 关闭（关闭后统一按排片票价）',
  `create_time`    DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`    DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='价格策略表（分区与特殊座位）';

INSERT INTO `gy_price_config` (`id`,`name`,`front_ratio`,`middle_ratio`,`back_ratio`,`couple_ratio`,`vip_ratio`,`front_percent`,`back_percent`,`enabled`,`update_time`)
VALUES (1,'默认价格策略',0.90,1.00,0.90,1.20,1.30,25.00,25.00,1,NOW());

-- ----------------------------
-- 18. 评价规则配置表（单行配置：每人每部电影最多评价次数）
-- ----------------------------
DROP TABLE IF EXISTS `gy_comment_config`;
CREATE TABLE `gy_comment_config` (
  `id`              BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
  `max_per_movie`   INT      NOT NULL DEFAULT 3 COMMENT '同一用户同一影片最多评价条数（含追评）',
  `create_time`     DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`     DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评价规则配置表';

INSERT INTO `gy_comment_config` (`id`,`max_per_movie`,`update_time`) VALUES (1,3,NOW());

SET FOREIGN_KEY_CHECKS = 1;

-- ----------------------------
-- 基础数据：管理员账号（用户名 admin / 密码 admin123，BCrypt 加密）
-- ----------------------------
INSERT INTO `gy_user` (`id`, `username`, `password`, `nickname`, `phone`, `email`, `avatar`, `role`, `status`, `create_time`, `update_time`)
VALUES (1, 'admin', '$2a$10$6X/1X7hRmuUDK.PcHhXLI.nRrCv0X8An8fgNLwYA/UxX4eTLm2p6u', '系统管理员', '13800000000', 'admin@guangyu-cinema.com', '/uploads/demo/admin.svg', 'ADMIN', 1, NOW(), NOW());

-- ----------------------------
-- 基础数据：电影分类
-- ----------------------------
INSERT INTO `gy_category` (`name`, `sort`, `create_time`, `update_time`) VALUES
('动作', 1, NOW(), NOW()),
('爱情', 2, NOW(), NOW()),
('科幻', 3, NOW(), NOW()),
('喜剧', 4, NOW(), NOW()),
('动画', 5, NOW(), NOW()),
('悬疑', 6, NOW(), NOW()),
('恐怖', 7, NOW(), NOW()),
('纪录片', 8, NOW(), NOW()),
('冒险', 9, NOW(), NOW()),
('剧情', 10, NOW(), NOW());
