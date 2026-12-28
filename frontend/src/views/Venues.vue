<template>
  <div>
    <div class="panel">
      <div class="toolbar">
        <input v-model.trim="query.keyword" placeholder="场地名称 / 编号 / 楼栋" @keyup.enter="search" />
        <select v-model="query.category">
          <option value="">全部类别</option>
          <option v-for="c in categories" :key="c" :value="c">{{ c }}</option>
        </select>
        <select v-model="query.status">
          <option value="">全部状态</option>
          <option value="1">可用</option>
          <option value="0">停用</option>
        </select>
        <button class="primary" @click="search">查询</button>
        <button @click="reset">重置</button>
        <span class="muted">共 {{ total }} 条</span>
      </div>
      <p v-if="error" class="error">{{ error }}</p>
      <table>
        <thead>
          <tr>
            <th>编号</th><th>名称</th><th>类别</th><th>楼栋</th><th>容纳人数</th>
            <th>开放时间</th><th>状态</th><th>说明</th><th v-if="canEdit">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="v in list" :key="v.id">
            <td>{{ v.code }}</td>
            <td>{{ v.name }}</td>
            <td>{{ v.category }}</td>
            <td>{{ v.building }}</td>
            <td>{{ v.capacity }}</td>
            <td>{{ v.openTime }}-{{ v.closeTime }}</td>
            <td>{{ v.status === 1 ? '可用' : '停用' }}</td>
            <td>{{ v.description || '-' }}</td>
            <td class="ops" v-if="canEdit">
              <button v-if="hasPerm('venue:update')" @click="startEdit(v)">编辑</button>
              <button v-if="hasPerm('venue:delete')" @click="remove(v)">删除</button>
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

    <div class="panel" v-if="hasPerm('venue:create')">
      <h3>{{ editId ? '编辑场地' : '新增场地' }}</h3>
      <p v-if="formError" class="error">{{ formError }}</p>
      <div class="form-row">
        <label>编号</label><input v-model.trim="form.code" :disabled="!!editId" placeholder="如 V007" />
        <label>名称</label><input v-model.trim="form.name" />
        <label>类别</label>
        <select v-model="form.category">
          <option v-for="c in categories" :key="c" :value="c">{{ c }}</option>
        </select>
        <label>楼栋</label><input v-model.trim="form.building" />
      </div>
      <div class="form-row">
        <label>容纳人数</label><input v-model.number="form.capacity" type="number" min="1" style="width:80px" />
        <label>开放</label><input v-model="form.openTime" type="time" /> ~ <input v-model="form.closeTime" type="time" />
        <label>状态</label>
        <select v-model.number="form.status"><option :value="1">可用</option><option :value="0">停用</option></select>
        <label>说明</label><input v-model.trim="form.description" style="flex:1;min-width:160px" />
      </div>
      <button class="primary" @click="save">{{ editId ? '保存修改' : '新增' }}</button>
      <button v-if="editId" style="margin-left:8px" @click="cancelEdit">取消</button>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import http from '../api/http'
import { hasPerm } from '../store'

const categories = ['教室', '会议室', '报告厅', '体育场馆']
const list = ref([])
const total = ref(0)
const pages = ref(0)
const page = ref(1)
const size = 10
const error = ref('')
const query = reactive({ keyword: '', category: '', status: '' })
const canEdit = computed(() => hasPerm('venue:update') || hasPerm('venue:delete'))

const editId = ref(null)
const formError = ref('')
const form = reactive({
  code: '', name: '', category: '教室', building: '', capacity: 30,
  openTime: '08:00', closeTime: '22:00', status: 1, description: ''
})

function buildParams() {
  const params = { page: page.value, size }
  if (query.keyword) params.keyword = query.keyword
  if (query.category) params.category = query.category
  if (query.status !== '') params.status = Number(query.status)
  return params
}

async function load() {
  error.value = ''
  try {
    const res = await http.get('/venues', { params: buildParams() })
    list.value = res.data.records
    total.value = res.data.total
    pages.value = res.data.pages
  } catch (e) {
    error.value = e.message
  }
}

function search() { page.value = 1; load() }
function reset() { query.keyword = ''; query.category = ''; query.status = ''; search() }
function go(p) { page.value = p; load() }

function startEdit(v) {
  editId.value = v.id
  Object.assign(form, {
    code: v.code, name: v.name, category: v.category, building: v.building, capacity: v.capacity,
    openTime: v.openTime, closeTime: v.closeTime, status: v.status, description: v.description || ''
  })
  formError.value = ''
  window.scrollTo(0, document.body.scrollHeight)
}

function cancelEdit() {
  editId.value = null
  formError.value = ''
  Object.assign(form, { code: '', name: '', category: '教室', building: '', capacity: 30, openTime: '08:00', closeTime: '22:00', status: 1, description: '' })
}

async function save() {
  formError.value = ''
  try {
    if (editId.value) {
      const { code, ...body } = form
      await http.put(`/venues/${editId.value}`, body)
    } else {
      await http.post('/venues', form)
    }
    cancelEdit()
    load()
  } catch (e) {
    formError.value = e.message
  }
}

async function remove(v) {
  if (!window.confirm(`确定删除场地「${v.name}」吗？`)) return
  try {
    await http.delete(`/venues/${v.id}`)
    load()
  } catch (e) {
    error.value = e.message
  }
}

onMounted(load)
</script>
