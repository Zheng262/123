# -*- coding: utf-8 -*-
"""
校园场地预约系统 后端接口自动化验证脚本（仅用 Python 标准库，无需安装第三方包）。

用途：逐项验证任务书要求——认证（注册/登录/退出后旧 Token 失效 401）、RBAC（5 表、3 角色、
接口级权限、无权限 403、改权限即时生效）、数据归属（改 ID 越权 403）、业务状态流转
（非法跳转 409）、服务端分页与搜索、参数校验 400、全局异常 404 等。

使用前提：
  1. 已在项目根目录执行 schema.sql 与 data.sql（或直接 source init.sql），保证种子数据一致；
  2. 后端已启动在 http://localhost:8080（后端代码未改动）。

运行（项目根目录）： python verify.py
"""

import json
import sys
import urllib.error
import urllib.request
from datetime import datetime, timedelta

BASE = "http://localhost:8080"
results = []


def call(method, path, token=None, body=None, raw_body=None):
    """发送 HTTP 请求，返回 (HTTP 状态码, 解析后的 JSON 或原始文本)。"""
    url = BASE + path
    data = None
    headers = {}
    if token:
        headers["Authorization"] = "Bearer " + token
    if raw_body is not None:
        data = raw_body.encode("utf-8")
        headers["Content-Type"] = "application/json"
    elif body is not None:
        data = json.dumps(body, ensure_ascii=False).encode("utf-8")
        headers["Content-Type"] = "application/json"
    req = urllib.request.Request(url, data=data, method=method, headers=headers)
    try:
        with urllib.request.urlopen(req, timeout=15) as resp:
            text = resp.read().decode("utf-8")
            try:
                return resp.status, json.loads(text)
            except ValueError:
                return resp.status, text
    except urllib.error.HTTPError as e:
        text = e.read().decode("utf-8", errors="replace")
        try:
            return e.code, json.loads(text)
        except ValueError:
            return e.code, text


def check(name, method, path, expected_status, token=None, body=None, raw_body=None,
          expect_message=None, expect_code=True):
    """执行一次接口调用并断言 HTTP 状态码（可选断言 message 与业务 code）。"""
    status, payload = call(method, path, token=token, body=body, raw_body=raw_body)
    ok = status == expected_status
    detail = ""
    if ok and expect_code and isinstance(payload, dict):
        ok = payload.get("code") == expected_status
        if not ok:
            detail = "返回体 code 与状态码不一致: %s" % payload
    if ok and expect_message is not None:
        msg = payload.get("message", "") if isinstance(payload, dict) else str(payload)
        ok = expect_message in msg
        if not ok:
            detail = "message 期望包含「%s」，实际「%s」" % (expect_message, msg)
    results.append((name, method + " " + path, expected_status, status, ok, detail))
    return status, payload


def ok(name, cond, detail=""):
    results.append((name, "-", "True", "True" if cond else "False", bool(cond), detail))
    return cond


def token_of(payload):
    return payload["data"]["token"] if isinstance(payload, dict) and payload.get("data") else None


def main():
    now = datetime.now()
    d1 = (now + timedelta(days=3)).replace(hour=10, minute=0, second=0, microsecond=0)
    d2 = (now + timedelta(days=5)).replace(hour=9, minute=0, second=0, microsecond=0)
    d3 = (now + timedelta(days=8)).replace(hour=18, minute=0, second=0, microsecond=0)
    d4 = (now + timedelta(days=9)).replace(hour=9, minute=0, second=0, microsecond=0)

    def fmt(dt):
        return dt.strftime("%Y-%m-%d %H:%M:%S")

    # ------------------------------------------------------------ A. 未认证与登录
    check("未携带 Token 访问业务接口返回 401", "GET", "/api/venues", 401)
    check("密码错误统一提示", "POST", "/api/auth/login", 401,
          body={"username": "admin", "password": "wrong123"}, expect_message="用户名或密码错误")
    check("用户不存在同样提示（不泄露账号是否存在）", "POST", "/api/auth/login", 401,
          body={"username": "no_such_user", "password": "abc123"}, expect_message="用户名或密码错误")

    status, p = check("管理员登录成功", "POST", "/api/auth/login", 200,
                      body={"username": "admin", "password": "123456"})
    admin_token = token_of(p)
    ok("管理员权限包含 sys:user:delete", "sys:user:delete" in p["data"]["userInfo"]["permissions"])
    ok("登录返回体不含 password 字段", "password" not in json.dumps(p, ensure_ascii=False))

    status, p = check("普通用户 student 登录成功", "POST", "/api/auth/login", 200,
                      body={"username": "student", "password": "123456"})
    student_token = token_of(p)
    ok("普通用户不含 booking:view-all",
       "booking:view-all" not in p["data"]["userInfo"]["permissions"])

    status, p = check("场地管理员 approver 登录成功", "POST", "/api/auth/login", 200,
                      body={"username": "approver", "password": "123456"})
    approver_token = token_of(p)
    approver_id = p["data"]["userInfo"]["id"]
    ok("场地管理员含 booking:approve 与 booking:view-all",
       {"booking:approve", "booking:view-all"}.issubset(set(p["data"]["userInfo"]["permissions"])))

    status, p = check("普通用户 student2 登录成功", "POST", "/api/auth/login", 200,
                      body={"username": "student2", "password": "123456"})
    student2_token = token_of(p)

    # ------------------------------------------------------------ B. 注册
    check("注册：密码不满足「≥6 位且含字母和数字」返回 400", "POST", "/api/auth/register", 400,
          body={"username": "tester1", "password": "abc", "nickname": "测试员"})
    check("注册：纯数字密码返回 400", "POST", "/api/auth/register", 400,
          body={"username": "tester2", "password": "123456", "nickname": "测试员"})
    check("注册：用户名重复返回 409", "POST", "/api/auth/register", 409,
          body={"username": "admin", "password": "abc123", "nickname": "重复"})
    status, p = check("注册成功", "POST", "/api/auth/register", 200,
                      body={"username": "tester1", "password": "abc123", "nickname": "测试员"})
    ok("新用户默认分配最低权限角色 USER", p["data"]["roleCodes"] == ["USER"])
    ok("注册返回不含 password 字段", "password" not in json.dumps(p, ensure_ascii=False))
    status, p = check("登录新注册用户", "POST", "/api/auth/login", 200,
                      body={"username": "tester1", "password": "abc123"})
    tester_token = token_of(p)
    ok("新用户仅 6 项权限", len(p["data"]["userInfo"]["permissions"]) == 6)

    check("普通用户访问场地管理接口 403", "POST", "/api/venues", 403, token=tester_token,
          body={"code": "V900", "name": "测试场地", "category": "教室", "building": "测试楼",
                "capacity": 10, "openTime": "08:00", "closeTime": "18:00"})
    check("普通用户访问用户列表 403", "GET", "/api/users", 403, token=tester_token)
    check("普通用户访问全部预约 403", "GET", "/api/bookings/all", 403, token=tester_token)
    check("普通用户访问角色列表 403", "GET", "/api/roles", 403, token=tester_token)
    check("普通用户查询本人预约 200", "GET", "/api/bookings", 200, token=tester_token)
    status, p = check("普通用户查询当前权限", "GET", "/api/auth/me", 200, token=tester_token)
    ok("当前用户权限接口返回 roles 与 permissions",
       p["data"]["roles"] == ["USER"] and len(p["data"]["permissions"]) == 6)

    # ------------------------------------------------------------ C. 管理员：用户 / 角色
    status, p = check("用户分页 page=1&size=2", "GET", "/api/users?page=1&size=2", 200, token=admin_token)
    ok("分页返回 2 条且 total>=4、pages>=2",
       len(p["data"]["records"]) == 2 and p["data"]["total"] >= 4 and p["data"]["pages"] >= 2)
    status, p = check("用户按关键字搜索 keyword=student2", "GET", "/api/users?keyword=student2", 200,
                      token=admin_token)
    ok("关键字搜索结果只含 student2", p["data"]["total"] == 1 and p["data"]["records"][0]["username"] == "student2")
    status, p = check("用户按角色筛选 roleCode=APPROVER", "GET", "/api/users?roleCode=APPROVER", 200,
                      token=admin_token)
    ok("角色筛选结果 total=1", p["data"]["total"] == 1)
    status, p = check("用户按状态筛选 status=1", "GET", "/api/users?status=1&page=1&size=50", 200,
                      token=admin_token)
    ok("状态筛选结果均 status=1", all(u["status"] == 1 for u in p["data"]["records"]))

    status, p = check("管理员新增用户（直接分配 APPROVER 角色）", "POST", "/api/users", 200, token=admin_token,
                      body={"username": "audit01", "password": "audit123", "nickname": "审计员",
                            "email": "audit@wzut.edu.cn", "roleIds": [2]})
    new_uid = p["data"]["id"]
    ok("新增用户角色为 APPROVER", p["data"]["roleCodes"] == ["APPROVER"])
    status, p = check("管理员修改用户信息", "PUT", "/api/users/%d" % new_uid, 200, token=admin_token,
                      body={"nickname": "审计员甲", "email": "audit@wzut.edu.cn", "phone": "13900000000"})
    ok("修改后姓名为审计员甲", p["data"]["nickname"] == "审计员甲")
    status, p = check("管理员为用户分配单个角色", "PUT", "/api/users/%d/roles" % new_uid, 200, token=admin_token,
                      body={"roleIds": [1, 3]})
    ok("多角色分配生效（ADMIN + USER）", set(p["data"]["roleCodes"]) == {"ADMIN", "USER"})
    check("管理员禁用用户", "PUT", "/api/users/%d/status" % new_uid, 200, token=admin_token, body={"status": 0})
    check("被禁用用户登录返回 403", "POST", "/api/auth/login", 403,
          body={"username": "audit01", "password": "audit123"}, expect_message="账号已被禁用")
    check("管理员启用用户", "PUT", "/api/users/%d/status" % new_uid, 200, token=admin_token, body={"status": 1})
    check("管理员删除用户", "DELETE", "/api/users/%d" % new_uid, 200, token=admin_token)
    check("删除当前登录账号被拒绝 400", "DELETE", "/api/users/1", 400, token=admin_token)
    check("删除存在预约记录的用户被拒绝 409", "DELETE", "/api/users/3", 409, token=admin_token)
    check("删除不存在的用户返回 404", "DELETE", "/api/users/99999", 404, token=admin_token)

    status, p = check("管理员查询角色列表", "GET", "/api/roles", 200, token=admin_token)
    ok("角色数量 >= 3 且含 ADMIN/APPROVER/USER",
       len(p["data"]) >= 3 and {"ADMIN", "APPROVER", "USER"}.issubset({r["code"] for r in p["data"]}))
    ok("角色返回体包含 permissionIds",
       all(isinstance(r.get("permissionIds"), list) for r in p["data"]))
    status, p = check("管理员查询权限项", "GET", "/api/permissions", 200, token=admin_token)
    ok("权限数 25 项，粒度到接口级", len(p["data"]) == 25)
    check("角色编码不合法返回 400", "POST", "/api/roles", 400, token=admin_token,
          body={"code": "admin", "name": "小写编码"})
    status, p = check("管理员新增角色", "POST", "/api/roles", 200, token=admin_token,
                      body={"code": "AUDITOR", "name": "审计员", "description": "只读审计"})
    new_role_id = p["data"]["id"]
    check("修改角色", "PUT", "/api/roles/%d" % new_role_id, 200, token=admin_token,
          body={"name": "审计员（只读）", "description": "只读审计"})
    status, p = check("给角色分配权限", "PUT", "/api/roles/%d/permissions" % new_role_id, 200,
                      token=admin_token, body={"permissionIds": [13, 17, 18]})
    ok("角色权限分配结果正确", sorted(p["data"]["permissionIds"]) == [13, 17, 18])
    check("删除内置角色被拒绝 400", "DELETE", "/api/roles/3", 400, token=admin_token)
    check("删除新建角色", "DELETE", "/api/roles/%d" % new_role_id, 200, token=admin_token)

    # ------------------------------------------------------------ D. 场地
    status, p = check("普通用户分页查询场地（类别=教室）", "GET",
                      "/api/venues?page=1&size=3&category=%E6%95%99%E5%AE%A4", 200, token=student_token)
    ok("场地分页 total=2 且每页最多 3 条", p["data"]["total"] == 2 and len(p["data"]["records"]) == 2)
    status, p = check("场地关键字搜索 keyword=报告厅", "GET",
                      "/api/venues?keyword=%E6%8A%A5%E5%91%8A%E5%8E%85", 200, token=student_token)
    ok("按名称关键字命中 1 个报告厅", p["data"]["total"] == 1)
    status, p = check("场地按类别筛选 category=报告厅", "GET",
                      "/api/venues?category=%E6%8A%A5%E5%91%8A%E5%8E%85", 200, token=student_token)
    ok("类别为报告厅的场地共 2 个（含 1 个停用）", p["data"]["total"] == 2)
    check("普通用户新增场地 403", "POST", "/api/venues", 403, token=student_token,
          body={"code": "V901", "name": "越权场地", "category": "教室", "building": "X",
                "capacity": 10, "openTime": "08:00", "closeTime": "18:00"})
    check("场地开放结束时间早于开始时间返回 400", "POST", "/api/venues", 400, token=approver_token,
          body={"code": "V902", "name": "时间非法", "category": "教室", "building": "X",
                "capacity": 10, "openTime": "18:00", "closeTime": "08:00"})
    check("场地类别不合法返回 400", "POST", "/api/venues", 400, token=approver_token,
          body={"code": "V903", "name": "类别非法", "category": "操场", "building": "X",
                "capacity": 10, "openTime": "08:00", "closeTime": "18:00"})
    status, p = check("场地管理员新增场地", "POST", "/api/venues", 200, token=approver_token,
                      body={"code": "V007", "name": "博学楼B101", "category": "教室",
                            "building": "博学楼B座", "capacity": 40, "openTime": "08:00",
                            "closeTime": "21:00", "description": "接口测试新增"})
    new_vid = p["data"]["id"]
    check("场地编号重复返回 409", "POST", "/api/venues", 409, token=approver_token,
          body={"code": "V007", "name": "重复编号", "category": "教室", "building": "B",
                "capacity": 10, "openTime": "08:00", "closeTime": "18:00"})
    status, p = check("场地管理员修改场地（改为停用）", "PUT", "/api/venues/%d" % new_vid, 200,
                      token=approver_token,
                      body={"name": "博学楼B101", "category": "教室", "building": "博学楼B座",
                            "capacity": 40, "openTime": "08:00", "closeTime": "21:00",
                            "status": 0, "description": "停用"})
    ok("修改后状态为停用", p["data"]["status"] == 0)
    check("删除已有预约记录的场地被拒绝 409", "DELETE", "/api/venues/1", 409, token=approver_token)
    check("删除新建场地", "DELETE", "/api/venues/%d" % new_vid, 200, token=approver_token)
    check("查询不存在的场地返回 404", "GET", "/api/venues/99999", 404, token=student_token)

    # ------------------------------------------------------------ E. 预约：创建 / 校验 / 归属 / 流转
    check("分页参数非法（size=0）返回 400", "GET", "/api/bookings?size=0", 400, token=student_token)
    check("分页参数非法（size=200 超过上限）返回 400", "GET", "/api/bookings?size=200", 400, token=student_token)

    base = {"venueId": 1, "title": "接口测试-班会", "purpose": "自动化测试",
            "startTime": fmt(d1), "endTime": fmt(d1 + timedelta(hours=2)), "attendeeCount": 20}

    check("预约：结束时间早于开始时间返回 400", "POST", "/api/bookings", 400, token=student_token,
          body={**base, "startTime": fmt(d1 + timedelta(hours=2)), "endTime": fmt(d1)})
    check("预约：人数超过场地容量返回 400", "POST", "/api/bookings", 400, token=student_token,
          body={**base, "attendeeCount": 61})
    check("预约：开始时间早于当前时间返回 400", "POST", "/api/bookings", 400, token=student_token,
          body={**base, "startTime": fmt(now - timedelta(hours=3)), "endTime": fmt(now - timedelta(hours=1))})
    check("预约：时段超出场地开放时间返回 400", "POST", "/api/bookings", 400, token=student_token,
          body={**base, "startTime": fmt(d1.replace(hour=6)), "endTime": fmt(d1.replace(hour=7))})
    check("预约：跨天时段返回 400", "POST", "/api/bookings", 400, token=student_token,
          body={**base, "endTime": fmt((d1 + timedelta(days=1)).replace(hour=9))})
    check("预约：缺少标题返回 400", "POST", "/api/bookings", 400, token=student_token,
          body={**base, "title": ""})
    check("预约：场地已停用返回 400", "POST", "/api/bookings", 400, token=student_token,
          body={**base, "venueId": 6})
    check("预约：场地不存在返回 404", "POST", "/api/bookings", 404, token=student_token,
          body={**base, "venueId": 9999})

    status, p = check("普通用户提交预约成功", "POST", "/api/bookings", 200, token=student_token, body=base)
    bx = p["data"]["id"]
    ok("新预约初始状态 PENDING 且单号以 BK 开头",
       p["data"]["status"] == "PENDING" and p["data"]["bookingNo"].startswith("BK"))
    ok("返回体带场地名称与申请人姓名",
       p["data"]["venueName"] == "博学楼A101" and p["data"]["applicantName"] == "林晨")

    status, p = check("我的预约分页查询", "GET", "/api/bookings?page=1&size=5", 200, token=student_token)
    ok("我的预约只包含本人数据", all(r["applicantId"] == 3 for r in p["data"]["records"]))
    status, p = check("我的预约按状态筛选 status=PENDING", "GET", "/api/bookings?status=PENDING", 200,
                      token=student_token)
    ok("状态筛选结果全部为 PENDING", all(r["status"] == "PENDING" for r in p["data"]["records"]))
    status, p = check("我的预约按关键字搜索", "GET", "/api/bookings?keyword=%E6%8E%A5%E5%8F%A3%E6%B5%8B%E8%AF%95", 200,
                      token=student_token)
    ok("关键字命中刚创建的预约", any(r["id"] == bx for r in p["data"]["records"]))
    check("非法状态值筛选返回 400", "GET", "/api/bookings?status=UNKNOWN", 400, token=student_token)
    check("查询不存在的预约返回 404", "GET", "/api/bookings/99999", 404, token=student_token)

    # 数据归属（防水平越权）：student2 操作 student 的预约
    check("越权查看他人预约详情 403", "GET", "/api/bookings/%d" % bx, 403, token=student2_token)
    check("越权查看他人预约日志 403", "GET", "/api/bookings/%d/logs" % bx, 403, token=student2_token)
    check("越权修改他人预约 403", "PUT", "/api/bookings/%d" % bx, 403, token=student2_token,
          body={**base, "title": "越权修改"})
    check("越权取消他人预约 403", "PUT", "/api/bookings/%d/cancel" % bx, 403, token=student2_token,
          body={"remark": "越权"})
    check("越权删除他人预约 403", "DELETE", "/api/bookings/%d" % bx, 403, token=student2_token)
    check("普通用户无审批权限 403", "PUT", "/api/bookings/%d/approve" % bx, 403, token=student_token,
          body={"remark": "自己批自己"})

    # 审批通过
    status, p = check("场地管理员审批通过", "PUT", "/api/bookings/%d/approve" % bx, 200, token=approver_token,
                      body={"remark": "同意，请按时使用"})
    ok("审批后状态 APPROVED 且记录审批人",
       p["data"]["status"] == "APPROVED" and p["data"]["approverId"] == approver_id)
    check("重复审批同一预约返回 409", "PUT", "/api/bookings/%d/approve" % bx, 409, token=approver_token,
          body={"remark": "再次审批"})
    check("已通过的预约不可修改 409", "PUT", "/api/bookings/%d" % bx, 409, token=student_token, body=base)
    check("同场地同时段再次提交冲突 409", "POST", "/api/bookings", 409, token=student_token,
          body={**base, "startTime": fmt(d1 + timedelta(hours=1)), "endTime": fmt(d1 + timedelta(hours=3))})
    check("他人同场地同时段提交同样冲突 409", "POST", "/api/bookings", 409, token=student2_token,
          body={**base, "startTime": fmt(d1 + timedelta(hours=1)), "endTime": fmt(d1 + timedelta(hours=3))})
    check("已驳回/已取消才可删除：已通过的预约删除返回 409", "DELETE", "/api/bookings/%d" % bx, 409,
          token=student_token)

    # 已通过 -> 取消 -> 终态不可再流转，且已取消可删除
    status, p = check("申请人取消已通过的预约", "PUT", "/api/bookings/%d/cancel" % bx, 200, token=student_token,
                      body={"remark": "活动冲突，取消"})
    ok("取消后状态 CANCELLED", p["data"]["status"] == "CANCELLED")
    check("已取消的预约不能再次审批 409", "PUT", "/api/bookings/%d/approve" % bx, 409, token=approver_token,
          body={"remark": "补批"})
    check("已取消的预约不能核销 409", "PUT", "/api/bookings/%d/complete" % bx, 409, token=approver_token,
          body={"remark": "核销"})
    check("已取消的预约可以删除", "DELETE", "/api/bookings/%d" % bx, 200, token=student_token)
    check("删除后查询返回 404", "GET", "/api/bookings/%d" % bx, 404, token=student_token)

    # ------------------------------------------------------------ F. 修改 -> 驳回；驳回后为终态
    base2 = {"venueId": 2, "title": "接口测试-待驳回", "purpose": "自动化测试",
             "startTime": fmt(d2), "endTime": fmt(d2 + timedelta(hours=2)), "attendeeCount": 15}
    status, p = check("提交第二张预约单", "POST", "/api/bookings", 200, token=student_token, body=base2)
    by = p["data"]["id"]
    status, p = check("本人修改待审批预约", "PUT", "/api/bookings/%d" % by, 200, token=student_token,
                      body={**base2, "title": "接口测试-已修改"})
    ok("修改后标题更新且仍为 PENDING",
       p["data"]["title"] == "接口测试-已修改" and p["data"]["status"] == "PENDING")
    check("驳回未填原因返回 400", "PUT", "/api/bookings/%d/reject" % by, 400, token=approver_token,
          body={"remark": ""})
    status, p = check("场地管理员驳回", "PUT", "/api/bookings/%d/reject" % by, 200, token=approver_token,
                      body={"remark": "该时段场地检修"})
    ok("驳回后状态 REJECTED 且记录意见",
       p["data"]["status"] == "REJECTED" and p["data"]["approveRemark"] == "该时段场地检修")
    check("已驳回的预约不能审批通过 409", "PUT", "/api/bookings/%d/approve" % by, 409, token=approver_token,
          body={"remark": "改判"})
    check("已驳回的预约不能取消 409", "PUT", "/api/bookings/%d/cancel" % by, 409, token=student_token,
          body={"remark": "取消"})
    check("已驳回的预约可以删除", "DELETE", "/api/bookings/%d" % by, 200, token=student_token)

    # ------------------------------------------------------------ G. 完成核销流程 + 日志
    base3 = {"venueId": 3, "title": "接口测试-核销", "purpose": "自动化测试",
             "startTime": fmt(d3), "endTime": fmt(d3 + timedelta(hours=2)), "attendeeCount": 100}
    status, p = check("提交第三张预约单", "POST", "/api/bookings", 200, token=student_token, body=base3)
    bz = p["data"]["id"]
    check("审批第三张预约单", "PUT", "/api/bookings/%d/approve" % bz, 200, token=approver_token,
          body={"remark": "同意"})
    status, p = check("场地管理员核销（已通过 -> 已完成）", "PUT", "/api/bookings/%d/complete" % bz, 200,
                      token=approver_token, body={"remark": "活动结束，场地已核验"})
    ok("核销后状态 COMPLETED", p["data"]["status"] == "COMPLETED")
    check("已完成不能再次核销 409", "PUT", "/api/bookings/%d/complete" % bz, 409, token=approver_token,
          body={"remark": "重复核销"})
    check("已完成不能驳回 409", "PUT", "/api/bookings/%d/reject" % bz, 409, token=approver_token,
          body={"remark": "驳回"})
    check("已完成不能取消 409", "PUT", "/api/bookings/%d/cancel" % bz, 409, token=student_token,
          body={"remark": "取消"})
    check("已完成不能删除 409", "DELETE", "/api/bookings/%d" % bz, 409, token=student_token)
    status, p = check("查询预约流转日志", "GET", "/api/bookings/%d/logs" % bz, 200, token=student_token)
    ok("日志依次记录 SUBMIT -> APPROVE -> COMPLETE 且带中文动作名",
       [l["action"] for l in p["data"]] == ["SUBMIT", "APPROVE", "COMPLETE"]
       and p["data"][0]["actionLabel"] == "提交预约")
    ok("日志包含操作人姓名与状态中文名",
       p["data"][1]["operatorName"] == "陈老师" and p["data"][1]["toStatusLabel"] == "已通过")
    status, p = check("全部预约分页查询（approver）", "GET", "/api/bookings/all?page=1&size=5", 200,
                      token=approver_token)
    ok("全部预约可看到他人数据", any(r["applicantId"] != approver_id for r in p["data"]["records"]))

    # ------------------------------------------------------------ H. 权限即时生效
    base4 = {"venueId": 4, "title": "接口测试-权限即时生效", "purpose": "自动化测试",
             "startTime": fmt(d4), "endTime": fmt(d4 + timedelta(hours=1)), "attendeeCount": 10}
    status, p = check("提交第四张预约单（用于权限实时生效验证）", "POST", "/api/bookings", 200,
                      token=student_token, body=base4)
    bw = p["data"]["id"]
    # 从 APPROVER 角色移除 booking:approve（权限 id=23），其余保留
    perms_without_approve = [i for i in range(13, 26) if i != 23]
    status, p = check("管理员收回 APPROVER 角色的 booking:approve 权限", "PUT", "/api/roles/2/permissions",
                      200, token=admin_token, body={"permissionIds": perms_without_approve})
    ok("APPROVER 角色权限已不含 23", 23 not in p["data"]["permissionIds"])
    check("权限收回后：旧 Token 审批立即返回 403（无需重新登录）", "PUT", "/api/bookings/%d/approve" % bw,
          403, token=approver_token, body={"remark": "应被拒绝"})
    status, p = check("权限收回后：/auth/me 实时反映最新权限", "GET", "/api/auth/me", 200, token=approver_token)
    ok("me 接口已不含 booking:approve", "booking:approve" not in p["data"]["permissions"])
    check("权限收回后：其他权限仍可用（查看全部预约 200）", "GET", "/api/bookings/all", 200, token=approver_token)
    check("管理员恢复 APPROVER 角色全部权限", "PUT", "/api/roles/2/permissions", 200, token=admin_token,
          body={"permissionIds": list(range(13, 26))})
    status, p = check("权限恢复后：同一旧 Token 审批成功（实时生效）", "PUT", "/api/bookings/%d/approve" % bw,
                      200, token=approver_token, body={"remark": "恢复权限后通过"})
    ok("审批后状态 APPROVED", p["data"]["status"] == "APPROVED")
    check("核销该预约", "PUT", "/api/bookings/%d/complete" % bw, 200, token=approver_token,
          body={"remark": "核销"})

    # ------------------------------------------------------------ I. 退出登录 / 禁用后旧 Token 失效
    status, p = check("tester1 登录获取 Token", "POST", "/api/auth/login", 200,
                      body={"username": "tester1", "password": "abc123"})
    old_token = token_of(p)
    check("退出前旧 Token 可用", "GET", "/api/auth/me", 200, token=old_token)
    check("退出登录", "POST", "/api/auth/logout", 200, token=old_token)
    check("退出后旧 Token 调用接口返回 401", "GET", "/api/bookings", 401, token=old_token)
    check("退出后旧 Token 查询当前用户返回 401", "GET", "/api/auth/me", 401, token=old_token)
    status, p = check("重新登录获取新 Token", "POST", "/api/auth/login", 200,
                      body={"username": "tester1", "password": "abc123"})
    new_token = token_of(p)
    ok("新 Token 与旧 Token 不同", new_token != old_token)
    check("新 Token 可正常访问", "GET", "/api/auth/me", 200, token=new_token)

    check("管理员禁用 student2", "PUT", "/api/users/4/status", 200, token=admin_token, body={"status": 0})
    check("禁用后旧 Token 立即失效 401", "GET", "/api/bookings", 401, token=student2_token)
    check("被禁用账号无法登录 403", "POST", "/api/auth/login", 403,
          body={"username": "student2", "password": "123456"})
    check("管理员恢复 student2", "PUT", "/api/users/4/status", 200, token=admin_token, body={"status": 1})
    check("恢复后 student2 可重新登录", "POST", "/api/auth/login", 200,
          body={"username": "student2", "password": "123456"})

    # ------------------------------------------------------------ J. 全局异常 / 接口文档
    status, p = check("访问不存在的接口返回 404 统一结构", "GET", "/api/not-exist", 404, token=admin_token)
    ok("404 响应为 {code,message,data} 结构", isinstance(p, dict) and "code" in p and "message" in p and "data" in p)
    check("非法 JSON 请求体返回 400", "POST", "/api/bookings", 400, token=student_token, raw_body="{bad json")
    check("时间格式错误返回 400", "POST", "/api/bookings", 400, token=student_token,
          body={**base, "startTime": "2027/01/01 10:00"})
    status, _ = check("OpenAPI 文档可访问", "GET", "/v3/api-docs", 200, expect_code=False)
    status2, _ = check("Swagger UI 可访问", "GET", "/swagger-ui/index.html", 200)
    # /swagger-ui/index.html 可能 302 到 /swagger-ui.html，单独容错
    if status2 in (301, 302, 303):
        results[-1] = (results[-1][0], results[-1][1], "200/302", str(status2), True, "")

    # ------------------------------------------------------------ 汇总
    passed = sum(1 for r in results if r[4])
    failed = [r for r in results if not r[4]]
    print("=" * 96)
    print("%-4s %-52s %-12s %-10s %s" % ("No", "检查项", "期望", "实际", "结果"))
    print("-" * 96)
    for i, (name, req, exp, act, success, detail) in enumerate(results, 1):
        print("%-4d %-52s %-12s %-10s %s%s" % (
            i, name[:50], str(exp), str(act), "PASS" if success else "FAIL",
            ("  <- " + detail) if detail else ""))
    print("=" * 96)
    print("合计 %d 项，通过 %d 项，失败 %d 项" % (len(results), passed, len(failed)))
    return 0 if not failed else 1


if __name__ == "__main__":
    sys.exit(main())
