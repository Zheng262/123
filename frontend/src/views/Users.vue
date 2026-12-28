<template>
  <div>
    <div class="panel">
      <div class="toolbar">
        <input v-model.trim="query.keyword" placeholder="用户名 / 姓名 / 邮箱" @keyup.enter="search" />
        <select v-model="query.status">
          <option value="">全部状态</option>
          <option value="1">正常</option>
          <option value="0">禁用</option>
        </select>
        <select v-model="query.roleCode">
          <option value="">全部角色</option>
          <option v-for="r in roles" :key="r.id" :value="r.code">{{ r.name }}</option>
        </select>
        <button class="primary" @click="search">查询</button>
        <button @click="reset">重置</button>
        <span class="muted">共 {{ total }} 条</span>
      </div>
      <p v-if="error" class="error">{{ error }}</p>
      <table>
        <thead>
          <tr><th>ID</th><th>用户名</th><th>姓名</th><th>邮箱</th><th>角色</th><th>状态</th><th>操作</th></tr>
        </thead>
        <tbody>
          <tr v-for="u in list" :key="u.id">
            <td>{{ u.id }}</td>
            <td>{{ u.username }}</td>
            <td>{{ u.nickname }}</td>
            <td>{{ u.email || '-' }}</td>
            <td>{{ (u.roleNames || []).join('、') }}</td>
            <td>{{ u.status === 1 ? '正常' : '禁用' }}</td>
            <td class="ops">
              <button v-if="hasPerm('sys:user:status')" @click="toggleStatus(u)">{{ u.status === 1 ? '禁用' : '启用' }}</button>
              <button v-if="hasPerm('sys:user:assign-role')" @click="startAssign(u)">分配角色</button>
              <button v-if="hasPerm('sys:user:delete')" @click="remove(u)">删除</button>
            </td>
          </tr>
          <tr v-if="!list.length"><td colspan="7" class="muted">暂无数据</td></tr>
        </tbody>
      </table>
      <div class="pager">
        <button :disabled="page <= 1" @click="go(page - 1)">上一页</button>
        <span>第 {{ page }} / {{ pages || 1 }} 页</span>
        <button :disabled="page >= pages" @click="go(page + 1)">下一页</button>
      </div>
    </div>

    <div class="panel" v-if="assignUser && hasPerm('sys:user:assign-role')">
      <h3>给「{{ assignUser.nickname }}（{{ assignUser.username }}）」分配角色</h3>
      <label v-for="r in roles" :key="r.id" style="margin-right:16px">
        <input type="checkbox" :value="r.id" v-model="assignRoleIds" /> {{ r.name }}（{{ r.code }}）
      </label>
      <div style="margin-top:10px">
        <button class="primary" @click="saveAssign">保存</button>
        <button style="margin-left:8px" @click="assignUser = null">取消</button>
      </div>
    </div>

    <div class="panel" v-if="hasPerm('sys:user:create')">
      <h3>新增用户</h3>
      <p v-if="formError" class="error">{{ formError }}</p>
      <div class="form-row">
        <label>用户名</label><input v-model.trim="form.username" />
        <label>密码</label><input v-model="form.password" placeholder="至少 6 位含字母数字" />
        <label>姓名</label><input v-model.trim="form.nickname" />
        <label>邮箱</label><input v-model.trim="form.email" />
      </div>
      <div class="form-row">
        <label>角色</label>
        <label v-for="r in roles" :key="r.id" style="margin-right:12px">
          <input type="checkbox" :value="r.id" v-model="form.roleIds" /> {{ r.name }}
        </label>
      </div>
      <button class="primary" @click="create">新增</button>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import http from '../api/http'
import { hasPerm } from '../store'

const list = ref([])
const roles = ref([])
const total = ref(0)
const pages = ref(0)
const page = ref(1)
const size = 10
const query = reactive({ keyword: '', status: '', roleCode: '' })
const error = ref('')

const assignUser = ref(null)
const assignRoleIds = ref([])

const formError = ref('')
const form = reactive({ username: '', password: '', nickname: '', email: '', roleIds: [] })

async function load() {
  error.value = ''
  const params = { page: page.value, size }
  if (query.keyword) params.keyword = query.keyword
  if (query.status !== '') params.status = Number(query.status)
  if (query.roleCode) params.roleCode = query.roleCode
  try {
    const res = await http.get('/users', { params })
    list.value = res.data.records
    total.value = res.data.total
    pages.value = res.data.pages
  } catch (e) {
    error.value = e.message
  }
}

async function loadRoles() {
  try {
    const res = await http.get('/roles')
    roles.value = res.data
  } catch (e) {
    roles.value = []
  }
}

function search() { page.value = 1; load() }
function reset() { query.keyword = ''; query.status = ''; query.roleCode = ''; search() }
function go(p) { page.value = p; load() }

async function toggleStatus(u) {
  try {
    await http.put(`/users/${u.id}/status`, { status: u.status === 1 ? 0 : 1 })
    load()
  } catch (e) {
    error.value = e.message
  }
}

function startAssign(u) {
  assignUser.value = u
  assignRoleIds.value = [...(u.roleIds || [])]
  window.scrollTo(0, document.body.scrollHeight)
}

async function saveAssign() {
  try {
    await http.put(`/users/${assignUser.value.id}/roles`, { roleIds: assignRoleIds.value })
    assignUser.value = null
    load()
  } catch (e) {
    error.value = e.message
  }
}

async function create() {
  formError.value = ''
  try {
    await http.post('/users', { ...form, roleIds: form.roleIds.length ? form.roleIds : null })
    Object.assign(form, { username: '', password: '', nickname: '', email: '', roleIds: [] })
    load()
  } catch (e) {
    formError.value = e.message
  }
}

async function remove(u) {
  if (!window.confirm(`确定删除用户「${u.username}」吗？`)) return
  try {
    await http.delete(`/users/${u.id}`)
    load()
  } catch (e) {
    error.value = e.message
  }
}

onMounted(() => { loadRoles(); load() })
</script>
