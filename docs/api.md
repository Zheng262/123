# 接口清单（共 34 个）

- 基础地址：`http://localhost:8080`，所有业务接口前缀 `/api`
- 认证方式：请求头 `Authorization: Bearer <token>`（ token 由 `POST /api/auth/login` 返回，有效期 7200 秒）
- 统一返回：`{ "code": 200, "message": "success", "data": ... }`
- `code` 与 HTTP 状态码一致：400 参数/业务校验失败，401 未认证或令牌失效，403 无权限，404 资源不存在，409 状态冲突，500 服务器错误
- Swagger 交互文档：<http://localhost:8080/swagger-ui.html>；OpenAPI JSON：<http://localhost:8080/v3/api-docs>

说明：下表「所需权限」为空表示登录即可访问；`—` 表示公开接口。

## 1. 认证 `/api/auth`

| 方法 | 路径 | 所需权限 | 说明 |
| --- | --- | --- | --- |
| POST | `/api/auth/register` | — | 注册。用户名 3-20 位字母数字下划线，唯一；密码 6-32 位且含字母与数字；默认分配 `USER` 角色 |
| POST | `/api/auth/login` | — | 登录。返回 token、有效期、角色与权限列表；失败统一提示「用户名或密码错误」 |
| POST | `/api/auth/logout` | 登录 | 退出登录：`token_version + 1`，此前签发的令牌立即失效 |
| GET | `/api/auth/me` | 登录 | 当前用户的 id、用户名、姓名、角色列表、权限码列表 |

**登录示例**

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"student","password":"123456"}'
```

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "token": "eyJhbGciOiJIUzM4NCJ9...",
    "tokenType": "Bearer",
    "expiresIn": 7200,
    "userInfo": {
      "id": 3, "username": "student", "nickname": "林晨",
      "roles": ["USER"],
      "permissions": ["booking:cancel", "booking:create", "booking:delete",
                      "booking:list", "booking:update", "venue:list"]
    }
  }
}
```

## 2. 用户管理 `/api/users`

| 方法 | 路径 | 所需权限 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/users?page=1&size=10&keyword=&status=&roleCode=` | `sys:user:list` | 分页查询用户；`keyword` 匹配用户名/姓名/邮箱，`status` 为 0/1，`roleCode` 按角色编码筛选 |
| GET | `/api/users/{id}` | `sys:user:list` | 用户详情（含 roleIds / roleCodes / roleNames） |
| POST | `/api/users` | `sys:user:create` | 新增用户；`roleIds` 可选，不传默认 `USER` |
| PUT | `/api/users/{id}` | `sys:user:update` | 修改姓名、邮箱、手机号（用户名不可改） |
| DELETE | `/api/users/{id}` | `sys:user:delete` | 删除用户；不能删自己；存在关联预约记录时返回 409 |
| PUT | `/api/users/{id}/status` | `sys:user:status` | 启用/禁用：`{"status":0}`；不能禁用自己；禁用后旧令牌立即 401 |
| PUT | `/api/users/{id}/roles` | `sys:user:assign-role` | 分配角色（整体覆盖）：`{"roleIds":[2,3]}`，至少一个 |

## 3. 角色与权限 `/api/roles`、`/api/permissions`

| 方法 | 路径 | 所需权限 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/roles` | `sys:role:list` | 全部角色，含各自 `permissionIds` |
| GET | `/api/roles/{id}` | `sys:role:list` | 角色详情 |
| POST | `/api/roles` | `sys:role:create` | 新增角色：`{"code":"AUDITOR","name":"审计员","description":"..."}`，编码大写字母开头 |
| PUT | `/api/roles/{id}` | `sys:role:update` | 修改角色名称与说明 |
| DELETE | `/api/roles/{id}` | `sys:role:delete` | 删除角色；内置角色与仍有用户的角色不可删 |
| PUT | `/api/roles/{id}/permissions` | `sys:role:assign-permission` | 分配权限（整体覆盖）：`{"permissionIds":[13,17,18]}`，**下一请求即生效** |
| GET | `/api/permissions` | `sys:permission:list` | 全部 25 项权限（id、code、name、module、description） |

## 4. 场地 `/api/venues`

| 方法 | 路径 | 所需权限 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/venues?page=1&size=10&keyword=&category=&status=` | `venue:list` | 分页查询；`keyword` 匹配名称/编号/楼栋；`category` 为 教室/会议室/报告厅/体育场馆；`status` 为 0/1 |
| GET | `/api/venues/{id}` | `venue:list` | 场地详情 |
| POST | `/api/venues` | `venue:create` | 新增场地；开放结束时间须晚于开始时间；编号唯一 |
| PUT | `/api/venues/{id}` | `venue:update` | 修改场地（含 status 启用/停用）；编号不可改 |
| DELETE | `/api/venues/{id}` | `venue:delete` | 删除场地；存在预约记录返回 409 |

**新增场地示例**

```bash
curl -X POST http://localhost:8080/api/venues \
  -H "Authorization: Bearer <approver_token>" -H "Content-Type: application/json" \
  -d '{"code":"V007","name":"博学楼B101","category":"教室","building":"博学楼B座",
       "capacity":40,"openTime":"08:00","closeTime":"21:00","description":"接口测试新增"}'
```

## 5. 预约 `/api/bookings`

| 方法 | 路径 | 所需权限 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/bookings?page=1&size=10&status=&keyword=` | `booking:list` | 分页查询**本人**预约；`status` 五选一；`keyword` 匹配标题/单号 |
| GET | `/api/bookings/all?page=&size=&status=&keyword=` | `booking:view-all` | 分页查询**全部**预约（含申请人、场地、审批人） |
| GET | `/api/bookings/{id}` | `booking:list` | 预约单详情；非本人且无 `booking:view-all` 返回 403 |
| GET | `/api/bookings/{id}/logs` | `booking:list` | 流转日志；权限同上 |
| POST | `/api/bookings` | `booking:create` | 提交预约：校验场地可用、时间合法、开放时段、容量、时段冲突；初始状态 `PENDING` |
| PUT | `/api/bookings/{id}` | `booking:update` | 修改预约；仅本人且状态为 `PENDING`，否则 403/409 |
| DELETE | `/api/bookings/{id}` | `booking:delete` | 删除预约；仅本人且状态为 `PENDING`/`REJECTED`/`CANCELLED` |
| PUT | `/api/bookings/{id}/cancel` | `booking:cancel` | 申请人取消：`PENDING`→`CANCELLED`；`APPROVED` 且未开始→`CANCELLED` |
| PUT | `/api/bookings/{id}/approve` | `booking:approve` | 审批通过：`PENDING`→`APPROVED`，可带 `{"remark":"同意"}`；再次检查时段冲突 |
| PUT | `/api/bookings/{id}/reject` | `booking:reject` | 驳回：`PENDING`→`REJECTED`，`remark` 必填，否则 400 |
| PUT | `/api/bookings/{id}/complete` | `booking:complete` | 核销：`APPROVED`→`COMPLETED` |

### 5.1 状态流转规则

```
PENDING  --审批通过(APPROVER/ADMIN)-->  APPROVED  --核销(APPROVER/ADMIN)--> COMPLETED  终态
   |--驳回(APPROVER/ADMIN, 必填原因)---> REJECTED   终态
   |--取消(申请人)---------------------> CANCELLED  终态
APPROVED --活动开始前取消(申请人)-------> CANCELLED  终态
```

其他任何跳转（如已驳回→已通过、已完成→已取消）由后端状态机拒绝并返回 409；并发修改用 `WHERE id=? AND status=旧状态` 的条件更新兜底。

### 5.2 提交预约示例

```bash
curl -X POST http://localhost:8080/api/bookings \
  -H "Authorization: Bearer <student_token>" -H "Content-Type: application/json" \
  -d '{"venueId":1,"title":"班级主题班会","purpose":"期末总结",
       "startTime":"2027-01-05 14:00:00","endTime":"2027-01-05 16:00:00","attendeeCount":40}'
```

```json
{
  "code": 200, "message": "success",
  "data": {
    "id": 7, "bookingNo": "BK20261229021501234",
    "venueId": 1, "venueName": "博学楼A101", "venueBuilding": "博学楼A座",
    "applicantId": 3, "applicantName": "林晨",
    "title": "班级主题班会", "purpose": "期末总结",
    "startTime": "2027-01-05 14:00:00", "endTime": "2027-01-05 16:00:00",
    "attendeeCount": 40,
    "status": "PENDING", "statusLabel": "待审批",
    "createdAt": "2026-12-29 02:15:01"
  }
}
```

### 5.3 常见错误响应

| 场景 | HTTP / code | message 示例 |
| --- | --- | --- |
| 令牌缺失或已退出 | 401 | 未登录或登录已过期 |
| 无权限（如普通用户访问 `/bookings/all`） | 403 | 无权限执行该操作 |
| 操作他人预约 | 403 | 无权取消他人的预约单 |
| 参数校验失败 | 400 | 密码长度需为 6-32 位，且同时包含字母和数字 |
| 时段冲突 / 非法状态 | 409 | 该场地在所选时段已被其他已通过的预约占用，请调整时间或更换场地 |
| 资源不存在 | 404 | 预约单不存在 |
