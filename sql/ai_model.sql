-- =============================================
-- 智融 MaaS - 完整数据库
-- =============================================

CREATE DATABASE IF NOT EXISTS `zhiron_maas` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE `zhiron_maas`;

-- ----------------------------
-- 0. 系统用户表
-- ----------------------------
DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user` (
  `user_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `username` varchar(64) NOT NULL COMMENT '用户名',
  `password` varchar(128) NOT NULL COMMENT '密码(BCrypt加密)',
  `nick_name` varchar(64) DEFAULT NULL COMMENT '昵称',
  `email` varchar(128) DEFAULT NULL COMMENT '邮箱',
  `phone` varchar(20) DEFAULT NULL COMMENT '手机号',
  `status` char(1) DEFAULT '1' COMMENT '状态(0停用 1正常)',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志(0存在 1删除)',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`user_id`),
  UNIQUE KEY `uk_username` (`username`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户表';

-- 初始用户: admin / 123456 (BCrypt加密)
INSERT INTO `sys_user` (`username`, `password`, `nick_name`, `status`) VALUES
('admin', '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '超级管理员', '1'),
('test', '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '测试用户', '1');

-- ----------------------------
-- 1. 模型配置表
-- ----------------------------
DROP TABLE IF EXISTS `ai_model_config`;
CREATE TABLE `ai_model_config` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `model_name` varchar(64) NOT NULL COMMENT '模型名称',
  `model_type` varchar(32) NOT NULL COMMENT '模型类型(deepseek/openai/qwen/zhipu)',
  `api_url` varchar(256) NOT NULL COMMENT 'API地址',
  `api_key` varchar(512) NOT NULL COMMENT 'API密钥',
  `model_version` varchar(64) DEFAULT NULL COMMENT '模型版本',
  `max_tokens` int(11) DEFAULT 4096 COMMENT '最大Token数',
  `temperature` decimal(3,2) DEFAULT 0.70 COMMENT '温度',
  `status` char(1) DEFAULT '1' COMMENT '状态(0停用 1正常)',
  `price_per1k_input` decimal(10,6) DEFAULT NULL COMMENT '输入token价格(每1000个)',
  `price_per1k_output` decimal(10,6) DEFAULT NULL COMMENT '输出token价格(每1000个)',
  `remark` varchar(256) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_model_type` (`model_type`, `status`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI模型配置表';

-- 初始数据
INSERT INTO `ai_model_config` (`model_name`, `model_type`, `api_url`, `api_key`, `model_version`, `max_tokens`, `temperature`, `status`, `price_per1k_input`, `price_per1k_output`, `remark`) VALUES
('DeepSeek-Chat', 'deepseek', 'https://api.deepseek.com/v1/chat/completions', 'sk-your-deepseek-api-key', 'deepseek-chat', 4096, 0.70, '1', 0.001000, 0.002000, 'DeepSeek对话模型'),
('GPT-4o', 'openai', 'https://api.openai.com/v1/chat/completions', 'sk-xxx', 'gpt-4o', 4096, 0.70, '1', 0.020000, 0.060000, 'OpenAI GPT-4o'),
('通义千问-Plus', 'qwen', 'https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions', 'sk-xxx', 'qwen-plus', 4096, 0.70, '1', 0.002000, 0.006000, '通义千问Plus模型'),
('智谱GLM-4', 'zhipu', 'https://open.bigmodel.cn/api/paas/v4/chat/completions', 'xxx', 'glm-4', 4096, 0.70, '1', 0.005000, 0.005000, '智谱GLM-4模型'),
('MiMo-v2.5-Pro', 'mimo', 'https://token-plan-cn.xiaomimimo.com/anthropic/v1/messages', 'tp-your-mimo-api-key', 'mimo-v2.5-pro', 4096, 0.70, '1', 0.002000, 0.006000, '小米MiMo-v2.5-Pro模型');

-- ----------------------------
-- 2. 调用日志表
-- ----------------------------
DROP TABLE IF EXISTS `ai_call_log`;
CREATE TABLE `ai_call_log` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `request_id` varchar(64) NOT NULL COMMENT '请求ID',
  `model_type` varchar(32) NOT NULL COMMENT '模型类型',
  `model_name` varchar(64) DEFAULT NULL COMMENT '模型名称',
  `prompt` text COMMENT '输入内容',
  `response` text COMMENT '输出内容',
  `prompt_tokens` int(11) DEFAULT 0 COMMENT '输入Token数',
  `completion_tokens` int(11) DEFAULT 0 COMMENT '输出Token数',
  `total_tokens` int(11) DEFAULT 0 COMMENT '总Token数',
  `cost_amount` decimal(10,6) DEFAULT 0.000000 COMMENT '费用(元)',
  `duration_ms` bigint(20) DEFAULT 0 COMMENT '耗时(毫秒)',
  `status` char(1) DEFAULT '1' COMMENT '状态(0失败 1成功)',
  `error_msg` varchar(512) DEFAULT NULL COMMENT '错误信息',
  `user_id` bigint(20) DEFAULT NULL COMMENT '用户ID',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_request_id` (`request_id`),
  KEY `idx_model_type` (`model_type`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI调用日志表';

-- ----------------------------
-- 3. 用户套餐表
-- ----------------------------
DROP TABLE IF EXISTS `sys_ai_plan`;
CREATE TABLE `sys_ai_plan` (
  `plan_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '套餐ID',
  `plan_name` varchar(64) NOT NULL COMMENT '套餐名称',
  `plan_code` varchar(32) NOT NULL COMMENT '套餐编码(free/pro/enterprise)',
  `total_quota` bigint(20) NOT NULL DEFAULT 0 COMMENT 'Token总配额',
  `price` decimal(10,2) DEFAULT 0.00 COMMENT '价格(元/月)',
  `model_access` varchar(512) DEFAULT 'deepseek,openai,qwen,zhipu' COMMENT '可访问模型(逗号分隔)',
  `rate_limit` int(11) DEFAULT 10 COMMENT 'QPS限制',
  `status` char(1) DEFAULT '1' COMMENT '状态(0停用 1正常)',
  `remark` varchar(256) DEFAULT NULL COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`plan_id`),
  UNIQUE KEY `uk_plan_code` (`plan_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI用户套餐表';

-- 初始套餐
INSERT INTO `sys_ai_plan` (`plan_name`, `plan_code`, `total_quota`, `price`, `model_access`, `rate_limit`, `remark`) VALUES
('免费版', 'free', 100000, 0.00, 'deepseek', 5, '免费体验，仅限DeepSeek'),
('专业版', 'pro', 5000000, 99.00, 'deepseek,openai,qwen,zhipu,mimo', 20, 'Pro用户，全模型访问'),
('企业版', 'enterprise', 50000000, 999.00, 'deepseek,openai,qwen,zhipu,mimo', 100, '企业用户，无限额度');

-- ----------------------------
-- 4. 用户套餐绑定表
-- ----------------------------
DROP TABLE IF EXISTS `sys_user_plan`;
CREATE TABLE `sys_user_plan` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint(20) NOT NULL COMMENT '用户ID',
  `plan_id` bigint(20) NOT NULL COMMENT '套餐ID',
  `used_quota` bigint(20) DEFAULT 0 COMMENT '已使用Token配额',
  `expire_time` datetime DEFAULT NULL COMMENT '过期时间',
  `status` char(1) DEFAULT '1' COMMENT '状态(0停用 1正常)',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_id` (`user_id`),
  KEY `idx_plan_id` (`plan_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户套餐绑定表';

-- 初始绑定（admin绑定专业版，test绑定免费版）
INSERT INTO `sys_user_plan` (`user_id`, `plan_id`, `used_quota`, `expire_time`, `status`) VALUES
(1, 2, 0, '2027-12-31 23:59:59', '1'),
(2, 1, 0, '2027-12-31 23:59:59', '1');

-- ----------------------------
-- 5. RBAC权限表
-- ----------------------------
DROP TABLE IF EXISTS `sys_role`;
CREATE TABLE `sys_role` (
  `role_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '角色ID',
  `role_name` varchar(64) NOT NULL COMMENT '角色名称',
  `role_key` varchar(64) NOT NULL COMMENT '角色标识',
  `status` char(1) DEFAULT '1' COMMENT '状态',
  `remark` varchar(256) DEFAULT NULL COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`role_id`),
  UNIQUE KEY `uk_role_key` (`role_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统角色表';

INSERT INTO `sys_role` (`role_name`, `role_key`, `remark`) VALUES
('超级管理员', 'admin', '拥有所有权限'),
('普通用户', 'user', '基础AI调用权限');

DROP TABLE IF EXISTS `sys_user_role`;
CREATE TABLE `sys_user_role` (
  `user_id` bigint(20) NOT NULL COMMENT '用户ID',
  `role_id` bigint(20) NOT NULL COMMENT '角色ID',
  PRIMARY KEY (`user_id`, `role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色关联表';

INSERT INTO `sys_user_role` VALUES (1, 1), (2, 2);

DROP TABLE IF EXISTS `sys_menu`;
CREATE TABLE `sys_menu` (
  `menu_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '菜单ID',
  `menu_name` varchar(64) NOT NULL COMMENT '菜单名称',
  `parent_id` bigint(20) DEFAULT 0 COMMENT '父菜单ID',
  `path` varchar(256) DEFAULT NULL COMMENT '路由地址',
  `component` varchar(256) DEFAULT NULL COMMENT '组件路径',
  `perms` varchar(128) DEFAULT NULL COMMENT '权限标识',
  `icon` varchar(64) DEFAULT NULL COMMENT '图标',
  `menu_type` char(1) DEFAULT 'M' COMMENT '类型(M目录 C菜单 F按钮)',
  `sort_order` int(11) DEFAULT 0 COMMENT '排序',
  `status` char(1) DEFAULT '1' COMMENT '状态',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`menu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统菜单表';

INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `path`, `component`, `perms`, `icon`, `menu_type`, `sort_order`) VALUES
(1, 'AI服务', 0, '/ai', NULL, NULL, 'el-icon-cpu', 'M', 1),
(2, 'AI对话', 1, 'chat', 'ai/chat/index', 'ai:chat:use', 'el-icon-chat-dot-round', 'C', 1),
(3, '模型管理', 1, 'model', 'ai/model/index', 'ai:model:list', 'el-icon-setting', 'C', 2),
(4, '调用日志', 1, 'log', 'ai/log/index', 'ai:log:list', 'el-icon-document', 'C', 3),
(5, '用户管理', 0, '/system', NULL, NULL, 'el-icon-user', 'M', 2),
(6, '套餐管理', 5, 'plan', 'system/plan/index', 'system:plan:list', 'el-icon-s-goods', 'C', 1);

DROP TABLE IF EXISTS `sys_role_menu`;
CREATE TABLE `sys_role_menu` (
  `role_id` bigint(20) NOT NULL COMMENT '角色ID',
  `menu_id` bigint(20) NOT NULL COMMENT '菜单ID',
  PRIMARY KEY (`role_id`, `menu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色菜单关联表';

-- admin拥有所有菜单权限
INSERT INTO `sys_role_menu` VALUES (1,1),(1,2),(1,3),(1,4),(1,5),(1,6);
-- user只有AI对话和日志权限
INSERT INTO `sys_role_menu` VALUES (2,1),(2,2),(2,4);

-- ----------------------------
-- 6. 钱包表
-- ----------------------------
DROP TABLE IF EXISTS `sys_wallet`;
CREATE TABLE `sys_wallet` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint(20) NOT NULL COMMENT '用户ID',
  `balance` decimal(12,2) DEFAULT 0.00 COMMENT '余额(元)',
  `total_recharged` decimal(12,2) DEFAULT 0.00 COMMENT '累计充值',
  `total_consumed` decimal(12,2) DEFAULT 0.00 COMMENT '累计消费',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户钱包表';

-- 初始钱包
INSERT INTO `sys_wallet` (`user_id`, `balance`, `total_recharged`, `total_consumed`) VALUES
(1, 150.00, 200.00, 50.00),
(2, 10.00, 10.00, 0.00);

-- ----------------------------
-- 7. 交易记录表
-- ----------------------------
DROP TABLE IF EXISTS `sys_transaction`;
CREATE TABLE `sys_transaction` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint(20) NOT NULL COMMENT '用户ID',
  `type` varchar(32) NOT NULL COMMENT '类型(recharge/consume/refund)',
  `amount` decimal(12,2) NOT NULL COMMENT '金额',
  `balance_after` decimal(12,2) DEFAULT NULL COMMENT '交易后余额',
  `description` varchar(256) DEFAULT NULL COMMENT '描述',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='交易记录表';

-- ----------------------------
-- 8. API Key表
-- ----------------------------
DROP TABLE IF EXISTS `sys_api_key`;
CREATE TABLE `sys_api_key` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint(20) NOT NULL COMMENT '用户ID',
  `api_key` varchar(128) NOT NULL COMMENT 'API Key',
  `name` varchar(64) DEFAULT NULL COMMENT '名称',
  `status` char(1) DEFAULT '1' COMMENT '状态(0停用 1正常)',
  `last_used` datetime DEFAULT NULL COMMENT '最后使用时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_api_key` (`api_key`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='API Key表';

-- ----------------------------
-- 9. 对话会话表
-- ----------------------------
DROP TABLE IF EXISTS `ai_conversation`;
CREATE TABLE `ai_conversation` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint(20) NOT NULL COMMENT '用户ID',
  `title` varchar(128) DEFAULT NULL COMMENT '对话标题',
  `model_type` varchar(32) NOT NULL COMMENT '模型类型',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='对话会话表';

-- ----------------------------
-- 10. 对话消息表
-- ----------------------------
DROP TABLE IF EXISTS `ai_message`;
CREATE TABLE `ai_message` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `conversation_id` bigint(20) NOT NULL COMMENT '会话ID',
  `role` varchar(16) NOT NULL COMMENT '角色(user/assistant)',
  `content` text NOT NULL COMMENT '消息内容',
  `tokens` int(11) DEFAULT 0 COMMENT 'Token数',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_conversation_id` (`conversation_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='对话消息表';

-- ----------------------------
-- 11. 文件附件表
-- ----------------------------
DROP TABLE IF EXISTS `ai_file_attachment`;
CREATE TABLE `ai_file_attachment` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `conversation_id` bigint(20) DEFAULT NULL COMMENT '会话ID',
  `message_id` bigint(20) DEFAULT NULL COMMENT '消息ID',
  `file_name` varchar(256) NOT NULL COMMENT '文件名',
  `file_path` varchar(512) NOT NULL COMMENT '文件路径',
  `file_type` varchar(64) DEFAULT NULL COMMENT '文件类型(MIME)',
  `file_size` bigint(20) DEFAULT NULL COMMENT '文件大小(字节)',
  `user_id` bigint(20) NOT NULL COMMENT '用户ID',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_conversation_id` (`conversation_id`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件附件表';

-- 对话历史菜单权限
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `path`, `component`, `perms`, `icon`, `menu_type`, `sort_order`) VALUES
(7, '对话历史', 1, 'history', 'ai/history/index', 'ai:history:list', 'el-icon-time', 'C', 4);
INSERT INTO `sys_role_menu` VALUES (1, 7), (2, 7);
