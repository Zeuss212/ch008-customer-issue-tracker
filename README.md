# CH-008 客户问题跟踪系统 (Customer Issue Tracker)

实现客户反馈问题从建档、创建工单、定级分类、指派负责人、受控状态流转、全程处理留痕到多维筛选、客户历史问题追溯及基础统计的全生命周期管理系统。

## 技术栈
- **前端**：Vue 3.4 + TypeScript 5 + Vite 5 + Element Plus + Pinia + Axios
- **后端**：Java 17 + Spring Boot 3.2 + MyBatis-Plus 3.5（含分页与 `@Version` 乐观锁）+ Flyway
- **数据库**：MySQL 8.0（InnoDB 数据持久化）
- **容器与编排**：Docker 多阶段构建 + Docker Compose + Kubernetes（Deployment / Service / PVC / ConfigMap）

## 核心特性
1. **客户管理与关联保护**：支持客户新增、编辑、启停；存在关联历史工单的客户禁止物理删除（`409 CUSTOMER_HAS_ISSUES`），仅允许停用，停用客户不可新建工单（`400 CUSTOMER_DISABLED`）。
2. **工单创建与分类定级**：绑定启用客户，校验五类问题分类（`BUG / CONSULT / PERFORMANCE / REQUIREMENT / DEPLOYMENT`）与四级严重程度（`P0 ~ P3`），自动生成单号 `ISS-YYYYMMDD-XXXX` 与首条 `CREATED` 记录。
3. **负责人指派与受控状态机**：
   - 状态流转白名单：`OPEN → IN_PROGRESS → RESOLVED → CLOSED`，支持 `RESOLVED → IN_PROGRESS` 退回及 `CLOSED → IN_PROGRESS` 重新打开；跨阶段非法跳转返回 `400 INVALID_STATUS_TRANSITION`。
   - 进入 `IN_PROGRESS` 前强制要求已指派负责人（`400 ASSIGNEE_REQUIRED`）；解决、退回、重开均强制校验非空说明并记录 `resolved_at` / `closed_at`。
   - 基于 `version` 字段实现乐观锁并发保护，并发旧版本提交返回 `409 CONCURRENT_MODIFICATION` 并回滚事务。
4. **不可篡改时间线（Append-only）**：人工备注与系统状态/负责人变更统一追加至 `issue_record`，不提供改删接口。
5. **多维检索、客户历史与基础统计**：支持 7 维条件组合分页查询（安全转义 `%/_` 通配符）、客户维度历史工单抽屉及 `GET /api/issues/stats` 实时状态与等级分布统计。

## 快速启动

### 方式一：Docker Compose 一键启动
```bash
docker compose up -d --build
# 前端访问：http://localhost:3000
# 后端健康检查：http://localhost:8080/actuator/health
```

### 方式二：本地开发启动
1. 启动 MySQL 8.0 并创建数据库 `issue_tracker`（或执行 `docker compose up -d mysql`）。
2. 启动后端（自动执行 Flyway 建表与种子数据脚本）：
   ```bash
   cd backend
   mvn spring-boot:run
   ```
3. 启动前端：
   ```bash
   cd frontend
   npm install
   npm run dev
   ```
   浏览器访问 `http://localhost:5173`。

### 方式三：Kubernetes 部署
```bash
kubectl create namespace issue-tracker
kubectl apply -f k8s/mysql.yaml -n issue-tracker
kubectl apply -f k8s/backend.yaml -n issue-tracker
kubectl apply -f k8s/frontend.yaml -n issue-tracker
```

## 文档索引
- 技术设计方案：[docs/technical-design.md](docs/technical-design.md)
- 自测说明：[docs/self-test-report.md](docs/self-test-report.md)
- AI Coding 使用说明：[docs/ai-coding-guide.md](docs/ai-coding-guide.md)
