# -*- coding: utf-8 -*-
"""
生成报告所用的 6 张示意图（PNG）。运行： python docs/diagrams/draw_diagrams.py
依赖： matplotlib；中文字体使用 Windows 自带微软雅黑 msyh.ttc。
"""
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.patches import FancyBboxPatch, FancyArrowPatch, Circle

import os

HERE = os.path.dirname(os.path.abspath(__file__))
FONT = "C:/Windows/Fonts/msyh.ttc"
BORDER = "#3c4a5a"
FILL = "#ffffff"
FILL_HEAD = "#e9eef4"
FILL_SOFT = "#f4f6f8"
TEXT = "#1f2328"
NOTE = "#444444"


def fp(size, bold=False):
    return matplotlib.font_manager.FontProperties(fname=FONT, size=size,
                                                 weight="bold" if bold else "normal")


def new_fig(w, h):
    fig, ax = plt.subplots(figsize=(w, h))
    ax.set_xlim(0, 100)
    ax.set_ylim(0, 100 * h / w)
    ax.axis("off")
    return fig, ax


def box(ax, x, y, w, h, text, fs=9, fc=FILL, ec=BORDER, lw=1.1, bold=False, align="center", radius=0.7):
    patch = FancyBboxPatch((x, y), w, h, boxstyle="round,pad=0,rounding_size=%.1f" % radius,
                           facecolor=fc, edgecolor=ec, linewidth=lw, zorder=2)
    ax.add_patch(patch)
    if align == "center":
        ax.text(x + w / 2, y + h / 2, text, ha="center", va="center", fontproperties=fp(fs, bold),
                color=TEXT, linespacing=1.45, zorder=3)
    else:
        ax.text(x + 1.2, y + h / 2, text, ha="left", va="center", fontproperties=fp(fs, bold),
                color=TEXT, linespacing=1.45, zorder=3)


def arrow(ax, p1, p2, label=None, fs=7.6, color=BORDER, ls="-", rad=0.0, lx=0, ly=0,
          style="-|>", lw=1.0):
    a = FancyArrowPatch(p1, p2, arrowstyle=style, mutation_scale=9, linewidth=lw, color=color,
                        linestyle=ls, connectionstyle="arc3,rad=%.2f" % rad,
                        shrinkA=1.5, shrinkB=1.5, zorder=4)
    ax.add_patch(a)
    if label:
        ax.text((p1[0] + p2[0]) / 2 + lx, (p1[1] + p2[1]) / 2 + ly, label, ha="center", va="center",
                fontproperties=fp(fs), color=NOTE, zorder=5,
                bbox=dict(boxstyle="round,pad=0.15", fc="white", ec="none", alpha=0.9))


def save(fig, name):
    path = os.path.join(HERE, name)
    fig.savefig(path, dpi=220, bbox_inches="tight", pad_inches=0.08, facecolor="white")
    plt.close(fig)
    print("saved", path)


# --------------------------------------------------------------------------- 图3-1 角色与功能
def fig_roles():
    fig, ax = new_fig(8.6, 5.2)
    cols = [
        ("普通师生（USER）", [
            "注册、登录、退出登录",
            "查询本人角色与权限",
            "分页浏览、搜索场地",
            "提交预约申请（待审批）",
            "修改本人待审批预约",
            "取消 / 删除本人预约",
            "查看本人预约与流转日志",
        ]),
        ("场地管理员（APPROVER）", [
            "普通师生的全部功能",
            "新增、修改、删除场地",
            "启用 / 停用场地",
            "查看全部预约（分页、筛选）",
            "审批通过（待审批→已通过）",
            "驳回预约（须填原因）",
            "核销预约（已通过→已完成）",
        ]),
        ("超级管理员（ADMIN）", [
            "场地管理员的全部功能",
            "分页查询、搜索用户",
            "新增、修改、删除用户",
            "启用 / 禁用用户",
            "给用户分配多个角色",
            "新增、修改、删除角色",
            "给角色分配权限（即时生效）",
        ]),
    ]
    top = 50.0
    h = 43.0
    w = 29.5
    gap = 4.0
    for i, (title, items) in enumerate(cols):
        x = 3.0 + i * (w + gap)
        box(ax, x, top - 7.0, w, 7.0, title, fs=10.2, fc=FILL_HEAD, bold=True, radius=0.0)
        box(ax, x, top - h, w, h - 7.0, "", fc=FILL, radius=0.0)
        body = "\n".join("· " + it for it in items)
        ax.text(x + 1.4, top - 7.0 - (h - 7.0) / 2, body, ha="left", va="center",
                fontproperties=fp(9.0), color=TEXT, linespacing=1.9, zorder=3)
    box(ax, 3.0, 1.0, 100 - 6.0, 5.2,
        "公共能力：统一返回格式 {code, message, data} · 全局异常处理 · @Valid 参数校验 · 服务端分页与条件搜索 · 预约时段冲突检测",
        fs=8.0, fc=FILL_SOFT)
    save(fig, "fig3-1_roles.png")


# --------------------------------------------------------------------------- 图3-2 系统总体架构
def fig_arch():
    fig, ax = new_fig(10.4, 7.8)
    # 浏览器层
    box(ax, 4, 64.0, 92, 9.4, "", fc=FILL_SOFT, radius=0.8)
    ax.text(6.0, 71.4, "浏览器（Vue 3.5 + Vue Router 4 + axios）  http://localhost:5173",
            fontproperties=fp(8.8, True), color=TEXT, va="center")
    pages = ["登录 / 注册", "场地列表", "我的预约", "预约审批", "用户管理", "角色权限"]
    pw = 13.4
    for i, p in enumerate(pages):
        box(ax, 6.5 + i * (pw + 1.3), 65.2, pw, 4.6, p, fs=7.9, fc="white")

    arrow(ax, (50, 63.6), (50, 58.6))
    ax.text(50, 61.0, "HTTP / JSON，统一前缀 /api，携带 Authorization: Bearer <token>；开发期由 Vite 代理转发到 8080",
            fontproperties=fp(7.6), color=NOTE, ha="center", va="center",
            bbox=dict(boxstyle="round,pad=0.2", fc="white", ec="none"))

    # 后端大框
    box(ax, 4, 9.2, 92, 48.2, "", fc="#fbfcfd", ec=BORDER, radius=0.8)
    ax.text(6.0, 54.6, "Spring Boot 3.3.6 后端（端口 8080，无状态会话 STATELESS）",
            fontproperties=fp(9.0, True), color=TEXT, va="center")

    box(ax, 6.5, 45.6, 59.5, 7.2,
        "Spring Security 过滤器链：JwtAuthenticationFilter\n校验签名/有效期 → 用户状态与令牌版本 → 实时加载角色权限写入 SecurityContext",
        fs=7.7, fc=FILL_HEAD)
    box(ax, 68.5, 45.6, 25.0, 7.2, "@Valid 参数校验\n@PreAuthorize 接口级鉴权", fs=7.7, fc=FILL_SOFT)
    arrow(ax, (50, 45.2), (50, 42.5))

    box(ax, 6.5, 34.4, 87.0, 7.6,
        "Controller 层（RESTful）：Auth / User / Role / Permission / Venue / Booking 六个控制器\n只接收参数并校验，用 @PreAuthorize(\"hasAuthority('权限码')\") 鉴权，返回 Result",
        fs=7.7, fc=FILL, align="left")
    arrow(ax, (50, 34.0), (50, 31.3))
    box(ax, 6.5, 23.2, 87.0, 7.6,
        "Service 层（业务规则）：Auth / User / Role / Venue / Booking 五个服务实现\n状态机校验 / 数据归属校验 / 时段冲突检测 / BCrypt 校验 / 事务控制，返回 VO",
        fs=7.7, fc=FILL, align="left")
    arrow(ax, (50, 22.8), (50, 20.1))
    box(ax, 6.5, 12.0, 87.0, 7.6,
        "Mapper 层（MyBatis-Plus 3.5.7）：BaseMapper 单表 CRUD + 分页插件 + @Select 自定义 SQL\n权限查询（用户→角色→权限）、时段冲突统计；Entity 不直接出参，统一转换 DTO / VO",
        fs=7.7, fc=FILL, align="left")

    arrow(ax, (50, 11.6), (50, 7.4))
    ax.text(51.5, 9.4, "JDBC（mysql-connector-j / HikariCP）", fontproperties=fp(7.4), color=NOTE, ha="left", va="center",
            bbox=dict(boxstyle="round,pad=0.15", fc="#fbfcfd", ec="none"))

    box(ax, 17.5, 0.8, 65.0, 5.8, "MySQL 8.0+ 数据库 campus_venue（库内 8 张表）\nRBAC：sys_user / sys_role / sys_permission / sys_user_role / sys_role_permission\n业务：venue / booking / booking_log（外键约束 + 唯一约束 + 时间戳）",
        fs=6.9, fc="#eef2f6")
    box(ax, 4, 0.8, 13.0, 5.8, "SpringDoc\nOpenAPI 3\n/swagger-ui", fs=6.8, fc=FILL_SOFT)
    box(ax, 83.0, 0.8, 13.0, 5.8, "JWT（HS384）\nBCrypt 加盐哈希\n令牌 2 小时过期", fs=6.8, fc=FILL_SOFT)
    save(fig, "fig3-2_arch.png")


# --------------------------------------------------------------------------- 图3-3 ER 图
def fig_er():
    fig, ax = new_fig(10.2, 8.4)

    def entity(x, y, w, h, title, rows):
        head = 3.4
        box(ax, x, y, w, h, "", fc="white", radius=0.4)
        box(ax, x, y + h - head, w, head, title, fs=8.4, fc=FILL_HEAD, bold=True, radius=0.4)
        usable = h - head - 1.2
        step = min(2.5, usable / max(1, len(rows)))
        ty = y + h - head - (usable - step * (len(rows) - 1)) / 2
        for r in rows:
            ax.text(x + 1.1, ty, r, ha="left", va="center", fontproperties=fp(7.3), color=TEXT, zorder=5)
            ty -= step

    entity(1.5, 56.5, 20.5, 23.5, "sys_user 用户表", ["PK id", "uk username", "password（BCrypt）", "nickname / email / phone", "status（1 正常 0 禁用）", "token_version 令牌版本", "created_at / updated_at"])
    entity(25.0, 62.0, 15.0, 11.0, "sys_user_role", ["PK id", "FK user_id", "FK role_id", "uk(user_id, role_id)"])
    entity(43.0, 56.5, 17.0, 23.5, "sys_role 角色表", ["PK id", "uk code", "name", "description", "created_at", "updated_at"])
    entity(63.0, 62.0, 15.0, 11.0, "sys_role_permission", ["PK id", "FK role_id", "FK permission_id", "uk(role_id, perm_id)"])
    entity(81.0, 59.0, 17.5, 19.5, "sys_permission 权限表", ["PK id", "uk code", "name", "module 所属模块", "description", "created_at"])

    entity(1.5, 18.0, 20.5, 24.0, "venue 场地表", ["PK id", "uk code 场地编号", "name / category", "building 楼栋", "capacity 容纳人数", "open_time / close_time", "status（1 可用 0 停用）", "description / 时间戳"])
    entity(38.0, 12.0, 25.0, 30.0, "booking 预约单表", ["PK id", "uk booking_no 单号", "FK venue_id", "FK applicant_id（申请人）", "FK approver_id（审批人）", "title / purpose", "start_time / end_time", "attendee_count（人数）", "status 状态（5 种）", "approve_remark / approved_at"])
    entity(74.5, 18.0, 24.0, 24.0, "booking_log 流转日志", ["PK id", "FK booking_id", "operator_id / operator_name", "action 动作", "from_status / to_status", "remark", "created_at"])

    # 关联
    for x1, x2 in [(22.0, 25.0), (40.0, 43.0), (60.0, 63.0), (78.0, 81.0)]:
        arrow(ax, (x1, 68.0), (x2, 68.0), None, lw=0.9)
        ax.text((x1 + x2) / 2, 70.0, "1:N", fontproperties=fp(6.8), ha="center", color=NOTE)
    arrow(ax, (22.0, 28.0), (38.0, 28.0), None, lw=0.9)
    ax.text(30.0, 30.0, "1:N", fontproperties=fp(7.2), ha="center", color=NOTE)
    arrow(ax, (63.0, 28.0), (74.5, 28.0), None, lw=0.9)
    ax.text(68.7, 30.0, "1:N", fontproperties=fp(7.2), ha="center", color=NOTE)

    arrow(ax, (12.0, 56.5), (42.0, 42.5), None, lw=0.9)
    ax.text(19.0, 51.2, "申请人 1:N", fontproperties=fp(7.2), ha="center", color=NOTE,
            bbox=dict(boxstyle="round,pad=0.15", fc="white", ec="none"))
    arrow(ax, (18.0, 56.5), (54.0, 42.5), None, lw=0.9, ls="--")
    ax.text(47.0, 52.2, "审批人 1:N（可为空）", fontproperties=fp(7.2), ha="center", color=NOTE,
            bbox=dict(boxstyle="round,pad=0.15", fc="white", ec="none"))

    ax.text(50, 5.0, "说明：PK 主键；uk 唯一约束；FK 外键；一对多用 1:N 标注。RBAC 五张表位于上部，业务三张表位于下部。",
            fontproperties=fp(7.6), color=NOTE, ha="center")
    save(fig, "fig3-3_er.png")


# --------------------------------------------------------------------------- 图3-4 状态流转
def fig_state():
    fig, ax = new_fig(10.2, 5.4)
    ax.add_patch(Circle((8.5, 35.0), 1.0, facecolor=TEXT, edgecolor=TEXT, zorder=3))
    box(ax, 18.0, 30.0, 16.0, 10.0, "待审批\nPENDING", fs=10, fc=FILL_HEAD, bold=True)
    box(ax, 46.0, 30.0, 16.0, 10.0, "已通过\nAPPROVED", fs=10, fc=FILL_HEAD, bold=True)
    box(ax, 75.0, 30.0, 16.0, 10.0, "已完成\nCOMPLETED", fs=10, fc=FILL_SOFT, bold=True)
    box(ax, 46.0, 8.0, 16.0, 10.0, "已驳回\nREJECTED", fs=10, fc=FILL_SOFT, bold=True)
    box(ax, 18.0, 8.0, 16.0, 10.0, "已取消\nCANCELLED", fs=10, fc=FILL_SOFT, bold=True)

    def plain_arrow(x1, y1, x2, y2):
        arrow(ax, (x1, y1), (x2, y2))

    plain_arrow(9.6, 35.0, 18.0, 35.0)
    ax.text(13.6, 37.8, "提交预约\n（普通师生）", fontproperties=fp(7.4), ha="center", va="center", color=NOTE)

    plain_arrow(34.0, 35.0, 46.0, 35.0)
    ax.text(40.0, 38.0, "审批通过\n（场地管理员）", fontproperties=fp(7.4), ha="center", va="center", color=NOTE)

    plain_arrow(62.0, 35.0, 75.0, 35.0)
    ax.text(68.5, 38.0, "核销\n（场地管理员）", fontproperties=fp(7.4), ha="center", va="center", color=NOTE)

    plain_arrow(26.0, 30.0, 26.0, 18.0)
    ax.text(27.4, 27.2, "取消（申请人）", fontproperties=fp(7.4), ha="left", va="center", color=NOTE)

    plain_arrow(54.0, 30.0, 54.0, 18.0)
    ax.text(55.6, 24.0, "驳回（场地管理员，须填原因）", fontproperties=fp(7.4), ha="left", va="center", color=NOTE)

    arrow(ax, (48.0, 30.0), (34.0, 18.0), None, ls="--", rad=0.1)
    ax.text(41.0, 21.0, "开始时间前取消（申请人）", fontproperties=fp(7.4), ha="center", va="center", color=NOTE,
            bbox=dict(boxstyle="round,pad=0.18", fc="white", ec="none"))

    ax.text(51.0, 2.2, "终态：已驳回 / 已取消 / 已完成——不可再流转；任何非法跳转均由后端状态机拒绝并返回 409",
            fontproperties=fp(8.0), color=NOTE, ha="center")
    save(fig, "fig3-4_state.png")


# --------------------------------------------------------------------------- 图4-1 登录与权限校验时序
def fig_seq():
    fig, ax = new_fig(8.4, 6.3)
    ymax = 100 * 6.3 / 8.4
    parts = [
        ("浏览器\n（Vue 3）", 8),
        ("JwtAuthentication\nFilter", 26),
        ("AuthController /\nAuthService", 47),
        ("MySQL\n（campus_venue）", 67),
        ("@PreAuthorize\n鉴权", 85),
    ]
    top = ymax - 2.0
    head_h = 6.4
    for name, x in parts:
        box(ax, x - 8.0, top - head_h, 16.0, head_h, name, fs=9.4, fc=FILL_HEAD, bold=True)
        ax.plot([x, x], [top - head_h, 1.5], linestyle=(0, (4, 3)), color="#8a96a3", linewidth=0.8, zorder=1)

    def msg(y, x1, x2, text, dashed=False, fs=8.9):
        arrow(ax, (x1, y), (x2, y), None, ls="--" if dashed else "-", lw=0.95)
        ax.text((x1 + x2) / 2, y + 1.35, text, ha="center", va="center", fontproperties=fp(fs), color=TEXT, zorder=6,
                bbox=dict(boxstyle="round,pad=0.18", fc="white", ec="none", alpha=0.95))

    ax.text(2.0, top - 9.2, "一、登录阶段", fontproperties=fp(9.3, True), color=TEXT)
    msg(top - 12.0, 8, 47, "POST /api/auth/login {username, password}")
    msg(top - 16.0, 47, 67, "SELECT * FROM sys_user WHERE username = ?")
    msg(top - 20.0, 67, 47, "返回用户记录（含 BCrypt 密码哈希）", dashed=True)
    ax.text(48.0, top - 23.6, "BCrypt.matches 校验；失败统一提示「用户名或密码错误」", fontproperties=fp(8.6), color=TEXT, ha="center")
    ax.text(48.0, top - 26.2, "成功则签发 JWT：sub=userId，ver=token_version，exp=2 小时", fontproperties=fp(8.6), color=TEXT, ha="center")
    msg(top - 29.0, 47, 8, "200 {token, roles, permissions}", dashed=True)

    ax.text(2.0, top - 32.6, "二、携带 Token 访问受保护接口", fontproperties=fp(9.3, True), color=TEXT)
    msg(top - 35.4, 8, 26, "GET /api/bookings/all（带 Bearer 令牌）")
    msg(top - 39.4, 26, 67, "按 userId 查 sys_user，比对 status 与 token_version")
    msg(top - 43.2, 67, 26, "版本一致、账号正常 → 实时查询角色权限码", dashed=True)
    ax.text(52.0, top - 46.6, "退出登录时 token_version + 1，旧令牌在此步版本不一致 → 返回 401", fontproperties=fp(8.6), color=TEXT, ha="center")
    msg(top - 50.0, 26, 85, "写入 SecurityContext，调用 @PreAuthorize(\"hasAuthority('booking:view-all')\")")
    ax.text(50.0, top - 53.4, "权限不足 → 403；管理员修改角色权限后，本步实时查询即按新权限判断，无需重新登录",
            fontproperties=fp(8.6), color=TEXT, ha="center")
    msg(top - 56.6, 47, 8, "200 统一返回体 {code, message, data}（或 403）", dashed=True)
    save(fig, "fig4-1_seq.png")


# --------------------------------------------------------------------------- 图4-2 权限校验流程
def fig_flow():
    fig, ax = new_fig(9.6, 6.8)
    ymax = 100 * 6.8 / 9.6
    cx = 37.0
    bw = 46.0

    steps = [
        ("收到 HTTP 请求（/api/**）", FILL_SOFT),
        ("是否携带 Authorization: Bearer 令牌？", FILL),
        ("JWT 签名、有效期校验", FILL),
        ("用户存在？启用？token_version 与令牌一致？", FILL),
        ("实时查询用户 → 角色 → 权限码，写入 SecurityContext", FILL),
        ("@PreAuthorize 校验接口权限码", FILL),
        ("@Valid 参数校验（Controller 层）", FILL),
        ("Service 业务校验：状态机 / 数据归属 / 时段冲突", FILL),
        ("Mapper 执行 SQL，返回 VO，统一包装 {code,message,data}", FILL_SOFT),
    ]
    h = 4.8
    gap = 2.3
    y = ymax - 3.0
    centers = []
    for i, (text, fc) in enumerate(steps):
        box(ax, cx - bw / 2, y - h, bw, h, text, fs=8.2, fc=fc)
        centers.append(y - h / 2)
        if i < len(steps) - 1:
            arrow(ax, (cx, y - h), (cx, y - h - gap))
        y = y - h - gap

    # 右侧否决分支
    rejects = [
        (1, "否 → 401 未登录或登录已过期"),
        (2, "否 → 401 令牌非法 / 已过期"),
        (3, "否 → 401 已退出或已被禁用"),
        (5, "无权限 → 403 无权限执行该操作"),
        (6, "校验失败 → 400 提示具体字段"),
        (7, "非法状态 409 / 越权 403 / 冲突 409"),
    ]
    for idx, text in rejects:
        cy = centers[idx]
        box(ax, 67.0, cy - 2.1, 31.0, 4.2, text, fs=7.8, fc=FILL_SOFT)
        arrow(ax, (cx + bw / 2, cy), (67.0, cy), ls="--")

    ax.text(cx, 1.5, "所有异常由全局异常处理器转换为统一返回结构，不向客户端暴露 Java 异常堆栈",
            fontproperties=fp(7.8), color=NOTE, ha="center")
    save(fig, "fig4-2_flow.png")


if __name__ == "__main__":
    fig_roles()
    fig_arch()
    fig_er()
    fig_state()
    fig_seq()
    fig_flow()
