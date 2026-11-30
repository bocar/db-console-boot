/// <reference types="vitest/config" />
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  // 相对路径：页面挂在 <context-path>/dbconsole/ 下，资源与 Worker 地址相对页面所在目录解析
  base: './',
  build: {
    target: 'es2022',
    chunkSizeWarningLimit: 4500,
  },
  test: {
    environment: 'jsdom',
  },
})
