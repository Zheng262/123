<template>
  <div class="login-wrap">
    <div class="login-box">
      <h2>校园场地预约系统</h2>
      <p class="muted">工业互联网应用系统后端技术 · 课程设计</p>
      <div class="tabs">
        <button :class="{ active: mode === 'login' }" @click="mode = 'login'">登录</button>
        <button :class="{ active: mode === 'register' }" @click="mode = 'register'">注册</button>
      </div>

      <form v-if="mode === 'login'" @submit.prevent="doLogin">
        <div class="row"><label>用户名</label><input v-model.trim="loginForm.username" autocomplete="username" /></div>
        <div class="row"><label>密码</label><input v-model="loginForm.password" type="password" autocomplete="current-password" /></div>
        <p v-if="error" class="error">{{ error }}</p>
        <button class="primary submit" type="submit" :disabled="loading">登录</button>
        <p class="muted tip">演示账号：admin / approver / student / student2，密码均为 123456</p>
      </form>

      <form v-else @submit.prevent="doRegister">
        <div class="row"><label>用户名</label><input v-model.trim="regForm.username" placeholder="3-20 位字母、数字或下划线" /></div>
        <div class="row"><label>密码</label><input v-model="regForm.password" type="password" placeholder="至少 6 位，含字母和数字" /></div>
        <div class="row"><label>姓名</label><input v-model.trim="regForm.nickname" /></div>
        <div class="row"><label>邮箱</label><input v-model.trim="regForm.email" /></div>
        <p v-if="error" class="error">{{ error }}</p>
        <p v-if="notice" class="notice">{{ notice }}</p>
        <button class="primary submit" type="submit" :disabled="loading">注册</button>
      </form>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import http from '../api/http'
import { setAuth } from '../store'

const router = useRouter()
const mode = ref('login')
const loading = ref(false)
const error = ref('')
const notice = ref('')

const loginForm = reactive({ username: '', password: '' })
const regForm = reactive({ username: '', password: '', nickname: '', email: '' })

async function doLogin() {
  error.value = ''
  loading.value = true
  try {
    const res = await http.post('/auth/login', loginForm)
    setAuth(res.data.token, res.data.userInfo)
    router.push('/bookings')
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}

async function doRegister() {
  error.value = ''
  notice.value = ''
  loading.value = true
  try {
    await http.post('/auth/register', regForm)
    notice.value = '注册成功，新用户已分配普通师生角色，请直接登录'
    loginForm.username = regForm.username
    loginForm.password = regForm.password
    mode.value = 'login'
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-wrap {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f6f8;
}
.login-box {
  width: 360px;
  padding: 28px 28px 20px;
  background: #fff;
  border: 1px solid #e3e5e9;
  border-radius: 4px;
}
h2 { margin: 0 0 4px; font-size: 18px; }
.tabs { display: flex; gap: 8px; margin: 16px 0 12px; }
.tabs button.active { border-color: #2f6fd0; color: #2f6fd0; }
.row { display: flex; align-items: center; gap: 8px; margin-bottom: 10px; }
.row label { width: 52px; color: #555; }
.row input { flex: 1; }
.submit { width: 100%; margin-top: 6px; padding: 7px 0; }
.tip { font-size: 12px; margin-top: 12px; }
.notice { color: #1e7b3c; margin: 6px 0; }
</style>
