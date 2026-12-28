<template>
  <div>
    <div class="panel">
      <div class="toolbar">
        <select v-model="filterStatus">
          <option value="">全部状态</option>
          <option v-for="s in STATUS_OPTIONS" :key="s.value" :value="s.value">{{ s.label }}</option>
        </select>
        <input v-model.trim="keyword" placeholder="标题 / 单号" @keyup.enter="search" />
        <button class="primary" @click="search">查询</button>
        <button @click="reset">重置</button>
        <span class="muted">共 {{ total }} 条</span>
      </div>
      <p v-if="error" class="error">{{ error }}</p>
      <table>
        <thead>
          <tr>
            <th>单号</th><th>场地</th><th>标题</th><th>时间段</th><th>人数</th>
            <th>状态</th><th>审批意见</th><th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="b in list" :key="b.id">
            <td>{{ b.bookingNo }}</td>
            <td>{{ b.venueName }}</td>
            <td>{{ b.title }}</td>
            <td>{{ b.startTime }} ~ {{ b.endTime }}</td>
            <td>{{ b.attendeeCount }}</td>
            <td><span class="tag" :class="b.status">{{ b.statusLabel }}</span></td>
            <td>{{ b.approveRemark || '-' }}</td>
            <td class="ops">
              <button v-if="b.status === 'PENDING' && hasPerm('booking:update')" @click="startEdit(b)">修改</button>
              <button v-if="(b.status === 'PENDING' || b.status === 'APPROVED') && hasPerm('booking:cancel')" @click="cancel(b)">取消</button>
              <button v-if="['PENDING', 'REJECTED', 'CANCELLED'].includes(b.status) && hasPerm('booking:delete')" @click="remove(b)">删除</button>
              <button @click="showLogs(b)">日志</button>
            </td>
          </tr>
          <tr v-if="!list.length"><td colspan="8" class="muted">暂无数据</td></tr>
        </tbody>
      </table>
      <div class="pager">
        <button :disabled="page <= 1" @click="go(page - 1)">上一页</button>
        <span>第 {{ page }} / {{ pages || 1 }} 页</span>
        <button :disabled="page >= pages" @click="go(page + 1)">下一页</button>
      </div>
    </div>

    <div class="panel" v-if="hasPerm('booking:create')">
      <h3>{{ editId ? '修改预约' : '提交预约' }}</h3>
      <p v-if="formError" class="error">{{ formError }}</p>
      <div class="form-row">
        <label>场地</label>
        <select v-model.number="form.venueId">
          <option :value="null">请选择</option>
          <option v-for="v in venues" :key="v.id" :value="v.id">{{ v.name }}（{{ v.building }}，{{ v.capacity }} 人）</option>
        </select>
        <label>标题</label><input v-model.trim="form.title" style="flex:1;min-width:180px" />
      </div>
      <div class="form-row">
        <label>开始</label><input v-model="form.startTime" type="datetime-local" />
        <label>结束</label><input v-model="form.endTime" type="datetime-local" />
        <label>人数</label><input v-model.number="form.attendeeCount" type="number" min="1" style="width:80px" />
        <label>用途</label><input v-model.trim="form.purpose" style="flex:1;min-width:160px" />
      </div>
      <button class="primary" @click="save">{{ editId ? '保存修改' : '提交' }}</button>
      <button v-if="editId" style="margin-left:8px" @click="resetForm">取消修改</button>
    </div>

    <div class="panel" v-if="logTitle">
      <h3>流转日志：{{ logTitle }}</h3>
      <table>
        <thead><tr><th>时间</th><th>操作人</th><th>动作</th><th>状态变化</th><th>备注</th></tr></thead>
        <tbody>
          <tr v-for="l in logs" :key="l.id">
            <td>{{ l.createdAt }}</td>
            <td>{{ l.operatorName }}</td>
            <td>{{ l.actionLabel }}</td>
            <td>{{ l.fromStatusLabel || '-' }} → {{ l.toStatusLabel }}</td>
            <td>{{ l.remark || '-' }}</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import http from '../api/http'
import { hasPerm, STATUS_OPTIONS } from '../store'

const list = ref([])
const venues = ref([])
const total = ref(0)
const pages = ref(0)
const page = ref(1)
const size = 10
const filterStatus = ref('')
const keyword = ref('')
const error = ref('')

const editId = ref(null)
const formError = ref('')
const form = reactive({ venueId: null, title: '', purpose: '', startTime: '', endTime: '', attendeeCount: 10 })

const logs = ref([])
const logTitle = ref('')

function toApiTime(v) {
  if (!v) return null
  const s = v.replace('T', ' ')
  return s.length === 16 ? `${s}:00` : s
}

function toInputTime(v) {
  return v ? v.replace(' ', 'T').slice(0, 16) : ''
}

async function load() {
  error.value = ''
  const params = { page: page.value, size }
  if (filterStatus.value) params.status = filterStatus.value
  if (keyword.value) params.keyword = keyword.value
  try {
    const res = await http.get('/bookings', { params })
    list.value = res.data.records
    total.value = res.data.total
    pages.value = res.data.pages
  } catch (e) {
    error.value = e.message
  }
}

async function loadVenues() {
  try {
    const res = await http.get('/venues', { params: { page: 1, size: 100, status: 1 } })
    venues.value = res.data.records
  } catch (e) {
    venues.value = []
  }
}

function search() { page.value = 1; load() }
function reset() { filterStatus.value = ''; keyword.value = ''; search() }
function go(p) { page.value = p; load() }

function resetForm() {
  editId.value = null
  formError.value = ''
  Object.assign(form, { venueId: null, title: '', purpose: '', startTime: '', endTime: '', attendeeCount: 10 })
}

function startEdit(b) {
  editId.value = b.id
  formError.value = ''
  Object.assign(form, {
    venueId: b.venueId,
    title: b.title,
    purpose: b.purpose || '',
    startTime: toInputTime(b.startTime),
    endTime: toInputTime(b.endTime),
    attendeeCount: b.attendeeCount
  })
}

async function save() {
  formError.value = ''
  const body = {
    venueId: form.venueId,
    title: form.title,
    purpose: form.purpose,
    startTime: toApiTime(form.startTime),
    endTime: toApiTime(form.endTime),
    attendeeCount: form.attendeeCount
  }
  try {
    if (editId.value) {
      await http.put(`/bookings/${editId.value}`, body)
    } else {
      await http.post('/bookings', body)
    }
    resetForm()
    load()
  } catch (e) {
    formError.value = e.message
  }
}

async function cancel(b) {
  const remark = window.prompt('请输入取消原因（可留空）', '')
  if (remark === null) return
  try {
    await http.put(`/bookings/${b.id}/cancel`, { remark })
    load()
  } catch (e) {
    error.value = e.message
  }
}

async function remove(b) {
  if (!window.confirm(`确定删除预约单「${b.title}」吗？`)) return
  try {
    await http.delete(`/bookings/${b.id}`)
    load()
  } catch (e) {
    error.value = e.message
  }
}

async function showLogs(b) {
  try {
    const res = await http.get(`/bookings/${b.id}/logs`)
    logs.value = res.data
    logTitle.value = b.bookingNo
  } catch (e) {
    error.value = e.message
  }
}

onMounted(() => { load(); loadVenues() })
</script>
