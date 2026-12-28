<template>
  <div>
    <p v-if="error" class="error">{{ error }}</p>
    <p v-if="notice" class="notice">{{ notice }}</p>

    <div class="panel" v-for="role in roles" :key="role.id">
      <div class="toolbar">
        <strong>{{ role.name }}</strong>
        <span class="muted">编码 {{ role.code }} — {{ role.description || '无说明' }}</span>
        <span style="flex:1"></span>
        <button class="primary" v-if="hasPerm('sys:role:assign-permission')" @click="savePerms(role)">保存权限</button>
        <button v-if="hasPerm('sys:role:delete')" @click="removeRole(role)">删除角色</button>
      </div>
      <div v-for="(items, module) in grouped" :key="module" class="form-row" style="align-items:flex-start">
        <label style="min-width:72px">{{ module }}</label>
        <div style="display:flex;flex-wrap:wrap;gap:6px 16px;flex:1">
          <label v-for="p in items" :key="p.id" :title="p.description">
            <input type="checkbox" :value="p.id" v-model="selected[role.id]" /> {{ p.name }}
            <span class="muted">（{{ p.code }}）</span>
          </label>
        </div>
      </div>
    </div>

    <div class="panel" v-if="hasPerm('sys:role:create')">
      <h3>新增角色</h3>
      <div class="form-row">
        <label>编码</label><input v-model.trim="form.code" placeholder="大写字母开头，如 AUDITOR" />
        <label>名称</label><input v-model.trim="form.name" />
        <label>说明</label><input v-model.trim="form.description" style="flex:1;min-width:160px" />
        <button class="primary" @click="create">新增</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import http from '../api/http'
import { hasPerm } from '../store'

const roles = ref([])
const perms = ref([])
const selected = reactive({})
const error = ref('')
const notice = ref('')
const form = reactive({ code: '', name: '', description: '' })

const grouped = computed(() => {
  const result = {}
  for (const p of perms.value) {
    if (!result[p.module]) result[p.module] = []
    result[p.module].push(p)
  }
  return result
})

async function load() {
  error.value = ''
  try {
    const [roleRes, permRes] = await Promise.all([http.get('/roles'), http.get('/permissions')])
    roles.value = roleRes.data
    perms.value = permRes.data
    for (const r of roles.value) {
      selected[r.id] = [...(r.permissionIds || [])]
    }
  } catch (e) {
    error.value = e.message
  }
}

async function savePerms(role) {
  error.value = ''
  notice.value = ''
  try {
    await http.put(`/roles/${role.id}/permissions`, { permissionIds: selected[role.id] })
    notice.value = `角色「${role.name}」的权限已保存，该角色用户的下一次请求即按新权限校验`
    load()
  } catch (e) {
    error.value = e.message
  }
}

async function create() {
  error.value = ''
  try {
    await http.post('/roles', form)
    Object.assign(form, { code: '', name: '', description: '' })
    load()
  } catch (e) {
    error.value = e.message
  }
}

async function removeRole(role) {
  if (!window.confirm(`确定删除角色「${role.name}」吗？`)) return
  try {
    await http.delete(`/roles/${role.id}`)
    load()
  } catch (e) {
    error.value = e.message
  }
}

onMounted(load)
</script>
