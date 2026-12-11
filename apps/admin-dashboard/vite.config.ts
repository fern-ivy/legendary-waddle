import vue from '@vitejs/plugin-vue'
import { defineConfig } from 'vite'

// 开发时挂在根路径（http://localhost:5175/），构建后挂在 /admin/（Nginx 子路径）
export default defineConfig(({ command }) => ({
  base: command === 'build' ? '/admin/' : '/',
  plugins: [vue()],
  server: {
    port: 5175,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
}))
