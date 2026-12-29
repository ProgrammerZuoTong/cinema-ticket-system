import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// 开发环境：/api 前缀转发到后端 /api/gy/v1；/uploads 直接转发（静态海报、头像）
export default defineConfig({
  plugins: [vue()],
  server: {
    host: '0.0.0.0',
    port: 5173,
    // 端口被占用时直接报错退出，避免静默改用 5174 导致误以为访问的是本站
    strictPort: true,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/api/, '/api/gy/v1')
      },
      '/uploads': {
        target: 'http://localhost:8080',
        changeOrigin: true
      }
    }
  }
})