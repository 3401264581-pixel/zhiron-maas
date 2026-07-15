# 智融 MaaS — AI多模型聚合调度与Token统一管理中台

## 项目介绍

智融 MaaS（Model as a Service）是一个企业级AI多模型聚合调度与Token统一管理中台，支持多AI模型（DeepSeek、OpenAI、通义千问、智谱）的统一接入、智能路由、流式输出、Token计费、RBAC权限控制、Sentinel限流等能力，可作为SaaS中台直接部署使用。

## 技术栈

### 后端
- SpringBoot 2.7.18 + MyBatis Plus 3.5.5
- Spring Cloud Alibaba 2021.0.5.0（Sentinel限流）
- JWT（jjwt 0.11.5，HMAC SHA256）
- Redis（缓存 + Token统计 + 权限缓存）
- MySQL 8.0
- Swagger 3.0

### 前端
- Vue 2 + Element UI
- Axios + Vue Router
- ECharts（数据可视化）

## 项目架构

```
                    ┌─────────────┐
                    │   Nginx:80  │
                    │  (前端静态)  │
                    └──────┬──────┘
                           │ /api/*
                    ┌──────▼──────┐
                    │ Backend:8081│
                    │ SpringBoot  │
                    └──────┬──────┘
                     ┌─────┴─────┐
                ┌────▼────┐ ┌────▼────┐
                │MySQL:3306│ │Redis:6379│
                └─────────┘ └─────────┘
```

### 核心链路
```
ChatController → Sentinel限流 → ChatServiceImpl
  → TokenDeductionService（配额检查）
  → ModelRouter → ModelFactory → Strategy（AI模型调用）
  → TokenStatistician（Redis统计）
  → AsyncLogRecorder（异步日志）
```

## 快速启动

### 方式一：Docker一键启动（推荐）

```bash
# 克隆项目后，在项目根目录执行
docker-compose up -d

# 查看服务状态
docker-compose ps

# 访问系统
# 前端：http://localhost
# 后端API：http://localhost:8081/api
# Swagger：http://localhost:8081/api/swagger-ui/
```

### 方式二：本地开发启动

**环境要求：** JDK 8+、Maven 3.6+、MySQL 8.0、Redis、Node.js 16+

```bash
# 1. 初始化数据库
mysql -u root -p < sql/ai_model.sql

# 2. 启动后端
cd zhiron-maas-ai
mvn clean package -DskipTests
java -jar target/*.jar

# 3. 启动前端
cd zhiron-maas-ui
npm install
npm run serve
```

## 默认账号

| 用户名 | 密码 | 角色 | 权限 |
|--------|------|------|------|
| admin | 123456 | 超级管理员 | 全部权限 |
| test | 123456 | 普通用户 | AI对话 + 调用日志 |

## API接口说明

### 认证接口
| 方法 | 路径 | 说明 |
|------|------|------|
| POST | /api/auth/login | 用户登录 |
| GET | /api/auth/info | 获取当前用户信息 |
| POST | /api/auth/logout | 用户登出 |

### AI调用接口
| 方法 | 路径 | 说明 |
|------|------|------|
| POST | /api/ai/chat | 同步Chat调用 |
| POST | /api/ai/chat/stream | SSE流式Chat调用 |

### 模型管理接口
| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/ai/model/list | 分页查询模型 |
| POST | /api/ai/model/add | 新增模型 |
| PUT | /api/ai/model/update | 更新模型 |
| DELETE | /api/ai/model/delete/{id} | 删除模型 |
| PUT | /api/ai/model/status/{id}/{status} | 启停模型 |

### 日志管理接口
| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/ai/log/list | 分页查询日志 |
| GET | /api/ai/log/stats/today | 今日统计 |
| GET | /api/ai/log/stats/model | 模型调用占比 |
| GET | /api/ai/log/stats/user | 用户调用排行 |

### 套餐管理接口
| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/ai/plan/list | 分页查询套餐 |
| POST | /api/ai/plan/add | 新增套餐 |
| PUT | /api/ai/plan/update | 更新套餐 |
| DELETE | /api/ai/plan/delete/{id} | 删除套餐 |
| PUT | /api/ai/plan/status/{id}/{status} | 启停套餐 |
| GET | /api/ai/plan/user/{userId} | 查询用户套餐 |

### Dashboard接口
| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/dashboard/overview | 概览数据 |
| GET | /api/dashboard/trend | 近7天趋势 |

## 核心功能

### AI能力
- 多模型策略路由（DeepSeek/OpenAI/通义千问/智谱）
- SSE流式输出（打字机效果）
- 统一Chat接口

### 安全能力
- JWT认证（2小时过期 + Token黑名单）
- RBAC权限控制（角色 + 菜单权限 + AOP切面）
- Sentinel三层限流（用户维度 + 模型维度 + 热点参数）

### 商业能力
- Token计费系统（套餐 + 扣费 + 模型权重）
- 用户配额管理
- 调用统计与趋势分析

### 产品能力
- Dashboard数据大屏
- 完整日志管理系统
- 模型管理CRUD
- 套餐管理系统

### 部署能力
- Docker一键部署（docker-compose up -d）
- 前后端分离部署
- 环境配置分离（dev/prod）
- MySQL/Redis自动初始化

## 目录结构

```
├── sql/                          # 数据库脚本
│   └── ai_model.sql              # 完整建表SQL + 初始数据
├── docker-compose.yml            # Docker编排
├── README.md                     # 项目说明
├── zhiron-maas-ai/               # 后端SpringBoot项目
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/zhiron/maas/ai/
│       │   ├── auth/             # 认证模块
│       │   ├── billing/          # 计费模块
│       │   ├── rbac/             # 权限模块
│       │   ├── sentinel/         # 限流模块
│       │   ├── sse/              # 流式模块
│       │   ├── controller/       # 控制器
│       │   ├── service/          # 服务层
│       │   ├── mapper/           # 数据访问
│       │   └── entity/           # 实体类
│       └── resources/
│           ├── application.yml
│           ├── application-dev.yml
│           ├── application-prod.yml
│           └── mapper/           # MyBatis XML
└── zhiron-maas-ui/               # 前端Vue项目
    ├── Dockerfile
    ├── nginx.conf
    ├── api/                      # API模块
    ├── layout/                   # 布局框架
    ├── router/                   # 路由配置
    ├── utils/                    # 工具类
    └── views/                    # 页面
```

## 项目截图

> 启动后访问 http://localhost 查看

- 登录页：http://localhost/login
- Dashboard：http://localhost/dashboard
- AI对话：http://localhost/ai/chat
- 模型管理：http://localhost/ai/model
- 调用日志：http://localhost/ai/log
- 套餐管理：http://localhost/ai/plan
