import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
// https://vite.dev/config/
export default defineConfig({
  plugins: [
    vue(),
  ],
  //base: '/manage/', // 部署的基础路径（若 K8s  ingress 配置了子路径，需对应修改，如 '/app/'）
  build: {
    outDir: 'dist', // 打包输出目录（默认 dist，无需修改）
    assetsDir: 'assets', // 静态资源目录
    rollupOptions: {
      // 若有特殊打包需求，可在此配置
    }
  },
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    },
  },
  server: {
    port: 5173,
    host: true,
    open: true,
    proxy: {
      '/api/v1/station': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: true
      },
      '/api': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: true
      },
      '/uploads': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: true
      }
    }
  },
})
