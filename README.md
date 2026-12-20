# bookseat

> 场馆座位预约系统：以「座位 × 时段」为最小资源单元，用 Redis 原子锁解决高并发下的重复占座问题。

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.0-brightgreen)
![MySQL](https://img.shields.io/badge/MySQL-8.0-blue)
![Redis](https://img.shields.io/badge/Redis-7.2-red)
![License](https://img.shields.io/badge/License-MIT-lightgrey)

## 背景

图书馆、自习室、体育馆等场馆在预约高峰期普遍存在三个问题：

1. **重复占用**：两人同时锁定同一座位，数据库出现两条预约记录
2. **锁不释放**：下单后放弃支付，座位长期占用，资源空转
3. **状态不一致**：缓存显示可约，数据库实际已占用，用户反复失败

本项目不追求功能新颖，重点是**保证这些操作在并发下不出错**。

## 设计要点

| # | 机制 | 解决的问题 |
|---|---|---|
| 1 | 时段切片（30 分钟预生成） | 区间重叠判断复杂、查询慢 |
| 2 | Redis Lua 原子锁座 | 多时段批量锁的全成功或全失败 |
| 3 | `seat_slot(seat_id, slot_id)` 唯一索引 | 缓存失效时的最终一致性 |
| 4 | 请求号唯一索引 + 乐观锁 | 重复提交、并发覆盖 |
| 5 | 锁 TTL + 延迟任务 | 超时未支付自动释放 |

## 技术栈

| 层 | 技术 |
|---|---|
| 后端 | Java 21 / Spring Boot 4.2.0 / MyBatis-Plus |
| 数据 | MySQL 8.0 / Redis 7.2 |
| 前端 | Vue 3 + Element Plus（独立仓库，待建） |
| 压测 | Apache JMeter 5.6 |
| 构建 | Maven Wrapper（Maven 3.9.11） |

## 已验证结果

| 场景 | 结果 |
|---|---|
| 100 线程抢同一座位 | 成功 1 个，其余全部被拒 |
| 重复锁同一座位 | `success: false`，提示已被占用 |
| 锁 TTL | 约 900,000 ms（15 分钟）自动过期 |
| 多时段批量锁 | 2 个时段同时锁定，释放时同时删除 |

## 快速开始

### 1. 环境要求

- JDK 21
- MySQL 8.0
- Redis 7.x

### 2. 初始化数据库

```bash
mysql -u root -p < sql/01_schema.sql
```

### 3. 提供数据库密码

密码不写入仓库，启动时通过环境变量传入：

```bash
export SPRING_DATASOURCE_PASSWORD=你的密码   # Git Bash / Linux
set SPRING_DATASOURCE_PASSWORD=你的密码      # Windows cmd
```

IDEA 中在 `Run → Edit Configurations → Environment variables` 配置同名变量。

### 4. 启动

```bash
./mvnw spring-boot:run
```

默认端口 **8081**。

### 5. 验证

```bash
curl http://localhost:8081/api/ping
# {"app":"ok","db":"ok","redis":"ok"}
```

## 接口

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/ping` | 应用 / 数据库 / Redis 连通性检查 |
| POST | `/api/seat/lock` | 锁座，参数 `seatId`、`slots`、`requestId` |
| POST | `/api/seat/release` | 释放锁，需传加锁时的 `requestId` |
| GET | `/api/seat/ttl` | 查询锁剩余过期时间 |

锁座示例：

```bash
curl -X POST "http://localhost:8081/api/seat/lock"   --data-urlencode "seatId=1"   --data-urlencode "slots=2026-12-10#14:00,2026-12-10#14:30"   --data-urlencode "requestId=req-001"
```

## 目录结构

```
bookseat/
├─ src/main/java/com/syw/bookseat/
│   ├─ controller/     接口层
│   ├─ service/        业务逻辑
│   ├─ mapper/         数据访问（待建）
│   ├─ entity/         数据库实体（待建）
│   ├─ dto/ vo/        入参出参（待建）
│   ├─ config/         配置类（待建）
│   ├─ common/         统一返回、异常（待建）
│   ├─ job/            定时任务（待建）
│   └─ security/       鉴权（待建）
├─ src/main/resources/
│   ├─ application.properties
│   └─ lua/            锁座脚本
├─ sql/                建表脚本（18 张表）
├─ docs/               架构说明
├─ jmeter/             压测计划
└─ README.md
```

## 开发进度

- [x] 环境与项目初始化
- [x] MySQL / Redis 连通验证
- [x] Redis 原子锁座内核
- [x] 并发验证（100 线程 → 1 成功）
- [x] 用户与权限（JWT + 角色校验）
- [x] 场馆 / 区域 / 座位资源管理
- [x] 时段生成与座位图查询
- [x] 预约订单与模拟支付
- [x] 订单超时释放（定时任务）
- [ ] 签到核销
- [ ] 候补排队
- [ ] 信用与违约
- [ ] 统计与通知

## 常见问题

| 现象 | 原因 | 解决 |
|---|---|---|
| `Access denied for user 'root'` | 未设置密码环境变量 | 配置 `SPRING_DATASOURCE_PASSWORD` |
| `Port 8081 was already in use` | 端口被占用 | 改 `server.port` 或结束占用进程 |
| `Unable to connect to Redis` | Redis 未启动 | 启动 `redis-server` |
| `Public Key Retrieval is not allowed` | MySQL 8 默认认证 | 见 docs/架构说明.md |

## License

[MIT](LICENSE)
