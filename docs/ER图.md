# 数据库 ER 图

> 对应 `sql/01_schema.sql`，共 18 张表
> 内容来源：表结构本身（`seat_slot` 唯一索引是核心约束）

## 核心实体关系

```mermaid
erDiagram
    sys_user ||--o{ sys_user_role : "拥有"
    sys_role ||--o{ sys_user_role : "分配"

    venue ||--o{ area : "包含"
    area ||--o{ seat : "包含"
    venue ||--o{ time_slot : "生成时段"
    seat ||--o{ seat_slot : "被锁定"
    time_slot ||--o{ seat_slot : "被锁定"

    sys_user ||--o{ reservation_order : "下单"
    venue ||--o{ reservation_order : "所在场馆"
    reservation_order ||--o{ seat_slot : "占用"
    reservation_order ||--o{ order_item : "明细"
    reservation_order ||--o{ payment_record : "支付"
    reservation_order ||--o| checkin_record : "核销"

    sys_user ||--o{ waitlist_entry : "候补"
    seat ||--o{ waitlist_entry : "对应座位"
    time_slot ||--o{ waitlist_entry : "对应时段"

    sys_user ||--o{ credit_record : "信用流水"
    sys_user ||--o{ notification : "通知"
    sys_user ||--o{ operation_log : "日志"
    venue ||--o{ statistics_daily : "日统计"
```

## 关键表字段

```mermaid
erDiagram
    sys_user {
        bigint id PK
        varchar username UK "登录名"
        varchar password "BCrypt"
        varchar nickname
        varchar phone
        int credit_score "信用分"
        tinyint status "1正常"
    }

    venue {
        bigint id PK
        varchar name
        varchar address
        time open_time
        time close_time
        tinyint status
    }

    area {
        bigint id PK
        bigint venue_id FK
        varchar name
        int row_count
        int col_count
    }

    seat {
        bigint id PK
        bigint area_id FK
        varchar seat_no "A12"
        int row_idx
        int col_idx
        tinyint type
        tinyint status
    }

    time_slot {
        bigint id PK
        bigint venue_id FK
        date slot_date
        time start_time
        time end_time
    }

    seat_slot {
        bigint id PK
        bigint seat_id FK
        bigint slot_id FK
        varchar status "AVAILABLE/HELD/RESERVED/CHECKED_IN"
        bigint order_id FK
        int version "乐观锁"
    }

    reservation_order {
        bigint id PK
        varchar order_no UK
        varchar request_id UK "幂等键"
        bigint user_id FK
        bigint venue_id FK
        decimal total_amount
        varchar status
        datetime expire_at
    }

    order_item {
        bigint id PK
        bigint order_id FK
        bigint seat_id FK
        bigint slot_id FK
        decimal price
    }

    waitlist_entry {
        bigint id PK
        bigint user_id FK
        bigint seat_id FK
        bigint slot_id FK
        varchar status
        datetime enqueue_at
        datetime expire_at
    }
```

## 核心约束（答辩必讲）

1. **`seat_slot` 唯一索引 `uk_seat_slot(seat_id, slot_id)`**
   —— 防重座的最后一道防线：即使 Redis 锁失效、代码写错，数据库也不会出现两条占用同一座位时段的记录。
2. **`reservation_order` 唯一索引 `uk_request_id`**
   —— 幂等：同一请求重复提交只产生一条订单。
3. **`reservation_order` 唯一索引 `uk_order_no`**
   —— 订单号唯一。
4. **`seat_slot.version`**
   —— 乐观锁版本号，状态更新时 `WHERE status = ? AND version = ?`。

## 怎么看这张图

- **GitHub 网页**：直接打开本文件，Mermaid 自动渲染
- **IDEA**：打开本文件，安装 Markdown + Mermaid 插件可预览
- **导出图片**：把代码块贴到 https://mermaid.live 导出 PNG/SVG，放进论文或 PPT
- **从数据库反向生成**：IDEA Ultimate → Database 面板 → 选中 `seat_reserve` → 右键 → Diagrams → Show Visualization
