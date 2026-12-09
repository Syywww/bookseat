# bookseat

基于 Spring Boot 的场馆座位预约与并发锁座系统。

图书馆、自习室、体育馆等场馆在预约高峰期存在三个问题：座位重复占用、锁位不释放、缓存与数据库状态不一致。本项目以「座位 × 时段」为最小资源单元，通过 Redis 原子锁座、数据库唯一索引兜底、超时自动释放三条链路解决上述问题，并用压测数据验证。

## 技术栈

| 层 | 技术 |
|---|---|
| 后端 | Java 21 / Spring Boot 4.2.0 / MyBatis-Plus |
| 数据 | MySQL 8.0 / Redis 7.2 |
| 前端 | Vue 3 + Element Plus（独立仓库，待建） |
| 压测 | Apache JMeter 5.6 |
| 构建 | Maven（使用 Wrapper，Maven 3.9.11） |

## 本地启动

### 1. 准备中间件

- MySQL 8.0（服务名 `MySQL80`，端口 3306）
- Redis 7.2（项目外启动，端口 6379）

### 2. 初始化数据库

```bash
mysql -u root -p < sql/01_schema.sql
```

### 数据库密码

数据库密码**不写入仓库**。启动前通过环境变量提供：

```bash
export SPRING_DATASOURCE_PASSWORD=你的密码     # Git Bash / Linux
set SPRING_DATASOURCE_PASSWORD=你的密码        # Windows cmd
```

IDEA 中可在 `Run → Edit Configurations → Environment variables` 里配置同一变量。

### 3. 启动应用

```bash
./mvnw spring-boot:run
```

默认端口 **8081**（8080 常被本机其他程序占用）。

### 4. 健康检查

```bash
curl http://localhost:8081/api/ping
# {"app":"ok","db":"ok","redis":"ok"}
```

## 主要接口

| 接口 | 说明 |
|---|---|
| `GET /api/ping` | 应用、数据库、Redis 连通性检查 |
| `POST /api/seat/lock` | 锁座（参数 seatId、slots、requestId） |
| `POST /api/seat/release` | 释放锁 |
| `GET /api/seat/ttl` | 查询锁剩余过期时间 |

## 目录结构

```
bookseat/
├─ src/main/java/com/syw/bookseat/
│   ├─ controller/     接口层
│   ├─ service/        业务逻辑
│   ├─ mapper/         数据访问
│   ├─ entity/         数据库实体
│   ├─ dto/ vo/        入参出参
│   ├─ config/         配置类
│   ├─ common/         统一返回、异常、工具
│   ├─ job/            定时任务
│   └─ security/       鉴权
├─ src/main/resources/
│   ├─ application.properties
│   └─ lua/            锁座 Lua 脚本
├─ sql/                建表脚本
├─ docs/               设计与接口文档
├─ jmeter/             压测计划
└─ README.md
```

## 开发进度

- [x] 环境搭建与项目初始化
- [x] Spring Boot + MySQL + Redis 连通验证
- [x] Redis 原子锁座内核（Lua 脚本）
- [x] 并发验证：100 线程抢同一座位，成功数 = 1
- [ ] 用户与权限
- [ ] 场馆与座位资源
- [ ] 预约订单与支付
- [ ] 签到核销
- [ ] 候补排队
- [ ] 信用与违约
- [ ] 统计与通知

## 设计要点

1. **时段切片**：营业时间按 30 分钟预生成时段，预约以「座位 × 时段」为单位，冲突判断退化为一次唯一索引查询。
2. **原子锁座**：多座位多时段在单个 Lua 脚本内完成「检查全部 + 写入全部」，避免半成功。
3. **数据库兜底**：`seat_slot(seat_id, slot_id)` 唯一索引是防重座的最终防线，缓存失效也不会超卖。
4. **超时释放**：锁带 TTL，订单超时未支付由延迟任务释放座位。
5. **接口幂等**：`reservation_order.request_id` 唯一索引，重复提交只产生一条订单。
