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
            <th>单号</th><th>申请人</th><th>场地</th><th>标题</th><th>时间段</th><th>人数</th>
            <th>状态</th><th>审批人 / 意见</th><th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="b in list" :key="b.id">
            <td>{{ b.bookingNo }}</td>
            <td>{{ b.applicantName }}</td>
            <td>{{ b.venueName }}</td>
            <td>{{ b.title }}</td>
            <td>{{ b.startTime }} ~ {{ b.endTime }}</td>
            <td>{{ b.attendeeCount }}</td>
            <td><span class="tag" :class="b.status">{{ b.statusLabel }}</span></td>
            <td>{{ b.approverName || '-' }}<span v-if="b.approveRemark"> / {{ b.approveRemark }}</span></td>
            <td class="ops">
              <button v-if="b.status === 'PENDING' && hasPerm('booking:approve')" @click="approve(b)">通过</button>
              <button v-if="b.status === 'PENDING' && hasPerm('booking:reject')" @click="reject(b)">驳回</button>
              <button v-if="b.status === 'APPROVED' && hasPerm('booking:complete')" @click="complete(b)">核销</button>
              <button @click="showLogs(b)">日志</button>
            </td>
          </tr>
          <tr v-if="!list.length"><td colspan="9" class="muted">暂无数据</td></tr>
        </tbody>
      </table>
      <div class="pager">
        <button :disabled="page <= 1" @click="go(page - 1)">上一页</button>
        <span>第 {{ page }} / {{ pages || 1 }} 页</span>
        <button :disabled="page >= pages" @click="go(page + 1)">下一页</button>
      </div>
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
import { onMounted, ref } from 'vue'
import http from '../api/http'
import { hasPerm, STATUS_OPTIONS } from '../store'

const list = ref([])
const total = ref(0)
const pages = ref(0)
const page = ref(1)
const size = 10
const filterStatus = ref('')
const keyword = ref('')
const error = ref('')
const logs = ref([])
const logTitle = ref('')

async function load() {
  error.value = ''
  const params = { page: page.value, size }
  if (filterStatus.value) params.status = filterStatus.value
  if (keyword.value) params.keyword = keyword.value
  try {
    const res = await http.get('/bookings/all', { params })
    list.value = res.data.records
    total.value = res.data.total
    pages.value = res.data.pages
  } catch (e) {
    error.value = e.message
  }
}

function search() { page.value = 1; load() }
function reset() { filterStatus.value = ''; keyword.value = ''; search() }
function go(p) { page.value = p; load() }

async function approve(b) {
  const remark = window.prompt('审批意见（可留空）', '同意')
  if (remark === null) return
  try {
    await http.put(`/bookings/${b.id}/approve`, { remark })
    load()
  } catch (e) {
    error.value = e.message
  }
}

async function reject(b) {
  const remark = window.prompt('驳回原因（必填）', '')
  if (remark === null) return
  try {
    await http.put(`/bookings/${b.id}/reject`, { remark })
    load()
  } catch (e) {
    error.value = e.message
  }
}

async function complete(b) {
  const remark = window.prompt('核销备注（可留空）', '活动结束，场地已核验')
  if (remark === null) return
  try {
    await http.put(`/bookings/${b.id}/complete`, { remark })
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
    window.scrollTo(0, document.body.scrollHeight)
  } catch (e) {
    error.value = e.message
  }
}

onMounted(load)
</script>
