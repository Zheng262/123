import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// 开发与预览环境都把 /api 代理到本机后端 8080 端口，避免跨域问题
const proxy = {
  '/api': {
    target: 'http://localhost:8080',
    changeOrigin: true
  }
}

export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    proxy
  },
  preview: {
    port: 4173,
    proxy
  }
})
