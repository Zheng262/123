<template>
  <router-view v-if="route.path === '/login'" />
  <div v-else class="layout">
    <header class="topbar">
      <div class="brand">校园场地预约系统</div>
      <nav class="nav">
        <router-link to="/venues">场地列表</router-link>
        <router-link to="/bookings">我的预约</router-link>
        <router-link v-if="hasPerm('booking:view-all')" to="/admin/bookings">预约审批</router-link>
        <router-link v-if="hasPerm('sys:user:list')" to="/admin/users">用户管理</router-link>
        <router-link v-if="hasPerm('sys:role:list')" to="/admin/roles">角色权限</router-link>
      </nav>
      <div class="me">
        <span>{{ state.user ? state.user.nickname : '' }}（{{ (state.user && state.user.roles || []).join(' / ') }}）</span>
        <button class="link" @click="logout">退出</button>
      </div>
    </header>
    <main class="main">
      <router-view />
    </main>
  </div>
</template>

<script setup>
import { useRoute, useRouter } from 'vue-router'
import http from './api/http'
import { state, clearAuth, hasPerm } from './store'

const route = useRoute()
const router = useRouter()

async function logout() {
  try {
    await http.post('/auth/logout')
  } catch (e) {
    // 即使后端提示令牌已失效，也照常清理本地登录态
  }
  clearAuth()
  router.push('/login')
}
</script>

<style>
* { box-sizing: border-box; }
body {
  margin: 0;
  font-family: "Microsoft YaHei", "PingFang SC", Arial, sans-serif;
  font-size: 14px;
  color: #222;
  background: #f5f6f8;
}
a { color: inherit; text-decoration: none; }
button {
  padding: 4px 12px;
  border: 1px solid #b6b9c0;
  border-radius: 3px;
  background: #fff;
  color: #222;
  cursor: pointer;
  font-size: 13px;
}
button.primary { border-color: #2f6fd0; background: #2f6fd0; color: #fff; }
button.link { border: none; background: none; color: #2f6fd0; padding: 0; }
button:disabled { opacity: 0.5; cursor: not-allowed; }
input, select, textarea {
  padding: 4px 8px;
  border: 1px solid #c8cbd2;
  border-radius: 3px;
  font-size: 13px;
  font-family: inherit;
}
.layout { min-height: 100vh; display: flex; flex-direction: column; }
.topbar {
  display: flex;
  align-items: center;
  gap: 24px;
  padding: 0 20px;
  height: 50px;
  background: #fff;
  border-bottom: 1px solid #e3e5e9;
}
.brand { font-weight: bold; font-size: 16px; }
.nav { display: flex; gap: 16px; flex: 1; }
.nav a { padding: 4px 2px; border-bottom: 2px solid transparent; }
.nav a.router-link-active { color: #2f6fd0; border-bottom-color: #2f6fd0; }
.me { display: flex; align-items: center; gap: 12px; color: #555; }
.main { padding: 20px; max-width: 1180px; width: 100%; margin: 0 auto; }
.panel { background: #fff; border: 1px solid #e3e5e9; border-radius: 4px; padding: 16px; margin-bottom: 16px; }
.panel h3 { margin: 0 0 12px; font-size: 15px; }
.toolbar { display: flex; flex-wrap: wrap; gap: 8px; align-items: center; margin-bottom: 12px; }
table { width: 100%; border-collapse: collapse; font-size: 13px; }
th, td { border: 1px solid #e3e5e9; padding: 6px 8px; text-align: left; }
th { background: #f7f8fa; font-weight: normal; color: #555; }
td.ops { white-space: nowrap; display: flex; gap: 6px; }
.tag { display: inline-block; padding: 0 6px; border-radius: 2px; font-size: 12px; line-height: 20px; }
.tag.PENDING { background: #fff4e0; color: #a05a00; }
.tag.APPROVED { background: #e6f2ff; color: #1a5fb4; }
.tag.REJECTED { background: #fdecec; color: #b3261e; }
.tag.CANCELLED { background: #f0f0f2; color: #666; }
.tag.COMPLETED { background: #e8f6ec; color: #1e7b3c; }
.pager { display: flex; gap: 8px; align-items: center; margin-top: 12px; color: #555; }
.form-row { display: flex; flex-wrap: wrap; gap: 8px; align-items: center; margin-bottom: 8px; }
.form-row label { color: #555; min-width: 72px; }
.error { color: #b3261e; margin: 8px 0; }
.muted { color: #888; }
</style>
