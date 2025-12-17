# DDB 分布式旅行预订系统

## 项目简介

本项目实现了一个完整的分布式旅行预订系统，支持航班、酒店、租车和客户管理。系统采用分布式架构，使用 RMI 进行远程通信，实现了 ACID 特性。

## 核心技术

### 1. 两阶段提交 (2PC) - 保证一致性
- **TransactionManager**：协调者，管理事务生命周期
- **ResourceManager**：参与者，管理具体资源
- **流程**：
  - 第一阶段：TM 向所有 RM 发送 prepare 请求
  - 第二阶段：根据投票结果，TM 发送 commit 或 abort 请求

### 2. 严格两阶段锁 (Strict 2PL) - 保证隔离性
- **LockManager**：实现读锁（共享锁）和写锁（排他锁）
- **锁升级**：支持从读锁升级到写锁
- **死锁检测**：基于超时机制（10 秒）
- **锁释放**：事务结束（commit/abort）时释放所有锁

### 3. Shadow Paging - 保证原子性
- **主表**：存储已提交的数据
- **事务表**：每个事务有独立的增量表
- **提交**：将事务表合并到主表
- **中止**：直接删除事务表

### 4. Java 序列化 - 持久化
- **主表**：`data/<tablename>`
- **事务表**：`data/<xid>/<tablename>`
- **事务日志**：`data/transactions.log`

### 5. RMI - 远程通信
- **TM**：端口 8080
- **WC**：端口 8081
- **RM**：端口 8082-8085

## 系统架构

```
Client
  ↓
WorkflowController (WC)
  ↓
TransactionManager (TM) ← → ResourceManager (RM)
                               ├─ RMFlights
                               ├─ RMRooms
                               ├─ RMCars
                               └─ RMCustomers
```

## 数据库表结构

### FLIGHTS
- **flightNum** (主键)：航班号
- **price**：座位价格
- **numSeats**：总座位数
- **numAvail**：可用座位数

### HOTELS
- **location** (主键)：地点
- **price**：房间价格
- **numRooms**：总房间数
- **numAvail**：可用房间数

### CARS
- **location** (主键)：地点
- **price**：租车价格
- **numCars**：总车辆数
- **numAvail**：可用车辆数

### CUSTOMERS
- **custName** (主键)：客户姓名

### RESERVATIONS
- **custName**：客户姓名
- **resvType**：预订类型（1=航班, 2=酒店, 3=租车）
- **resvKey**：预订键（航班号或地点）
- 主键：(custName, resvType, resvKey)

## 编译和运行

### 1. 编译

```batch
compile.bat
```

### 2. 启动组件

**按以下顺序启动：**

1. 启动 Transaction Manager：
```batch
start_tm.bat
```

2. 启动 Resource Managers（在不同的命令行窗口）：
```batch
start_rm.bat RMFlights
start_rm.bat RMRooms
start_rm.bat RMCars
start_rm.bat RMCustomers
```

3. 启动 Workflow Controller：
```batch
start_wc.bat
```

4. 运行 Client：
```batch
start_client.bat
```

## 故障注入

系统支持故障注入用于测试健壮性：

### TM 故障注入点
- **BeforeCommit**：在记录提交决定之前崩溃
- **AfterCommit**：在记录提交决定之后崩溃

### RM 故障注入点
- **AfterEnlist**：在加入事务后崩溃
- **BeforePrepare**：在准备之前崩溃
- **AfterPrepare**：在准备之后崩溃
- **BeforeCommit**：在提交之前崩溃
- **BeforeAbort**：在中止之前崩溃

### 使用方法
```java
// 通过 RMI 调用设置故障时机
tm.setDieTime("BeforeCommit");
rm.setDieTime("AfterPrepare");
```

## 故障恢复

系统启动时会自动恢复：

1. 加载事务日志 (`data/transactions.log`)
2. 加载主表和事务表
3. 重新获取锁 (`relockAll`)
4. 重新向 TM 注册 (`enlist`)

## 代码结构

```
DDB_project/
├── src/
│   ├── lockmgr/           # 锁管理器
│   │   ├── LockManager.java
│   │   ├── TPHashTable.java
│   │   ├── XObj.java
│   │   ├── TrxnObj.java
│   │   ├── DataObj.java
│   │   ├── WaitObj.java
│   │   ├── TimeObj.java
│   │   ├── DeadlockException.java
│   │   └── RedundantLockRequestException.java
│   └── transaction/       # 事务管理
│       ├── TransactionManager.java
│       ├── TransactionManagerImpl.java
│       ├── ResourceManager.java
│       ├── ResourceManagerImpl.java
│       ├── WorkflowController.java
│       ├── WorkflowControllerImpl.java
│       ├── Flight.java
│       ├── Hotel.java
│       ├── Car.java
│       ├── Customer.java
│       ├── Reservation.java
│       ├── ReservationKey.java
│       ├── ResourceItem.java
│       ├── RMTable.java
│       └── (异常类)
├── conf/
│   └── ddb.conf           # 配置文件
├── data/                  # 持久化数据目录
├── bin/                   # 编译输出目录
├── security-policy        # RMI 安全策略
├── compile.bat            # 编译脚本
├── start_tm.bat           # 启动 TM
├── start_rm.bat           # 启动 RM
├── start_wc.bat           # 启动 WC
└── start_client.bat       # 启动 Client
```

## 关键实现细节

### 1. 锁管理器 (LockManager)

**锁表结构**：
- `lockTable`：存储已授予的锁 (TrxnObj + DataObj)
- `stampTable`：存储等待起始时间 (TimeObj)
- `waitTable`：存储等待队列 (WaitObj)

**锁兼容性**：
```
         READ  WRITE
READ     √     ×
WRITE    ×     ×
```

**锁升级**：
- 事务持有 READ 锁，请求 WRITE 锁 → 升级
- 如果其他事务也持有锁 → 等待

### 2. Shadow Paging

**表层次结构**：
```
主表 (xid=-1, parent=null)
  ↑
事务表 (xid>0, parent=主表)
```

**读操作**：
1. 先查事务表 (本地增量)
2. 如果没有，再查主表

**写操作**：
- 只写事务表，不影响主表

**提交操作**：
1. 将事务表的所有修改合并到主表
2. 删除事务表
3. 释放所有锁

**中止操作**：
1. 直接删除事务表
2. 释放所有锁

### 3. 两阶段提交 (2PC)

**第一阶段 (Prepare)**：
```java
for each RM:
    if !rm.prepare(xid):
        canCommit = false
        break
```

**第二阶段 (Commit/Abort)**：
```java
if canCommit:
    for each RM:
        rm.commit(xid)
else:
    for each RM:
        rm.abort(xid)
```

## 测试

### 1. 基本功能测试
- 添加航班/酒店/租车
- 创建客户
- 预订航班/酒店/租车
- 查询可用性和价格
- 提交/中止事务

### 2. 并发测试
- 多个客户同时预订同一航班
- 锁冲突和死锁检测

### 3. 故障测试
- RM 在 prepare 后崩溃
- TM 在 commit 决定后崩溃
- 故障恢复验证

## 开发团队

DDB Project Team

## 许可证

本项目仅用于教学目的。

