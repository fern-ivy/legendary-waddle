import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// 开发时挂在根路径（http://localhost:5174/），构建后挂在 /vet/（Nginx 子路径）
export default defineConfig(({ command }) => ({
  base: command === 'build' ? '/vet/' : '/',
  plugins: [vue()],
  server: {
    host: '0.0.0.0',
    port: 5174,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
}))
