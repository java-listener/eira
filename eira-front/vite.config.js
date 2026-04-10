import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { fileURLToPath, URL } from 'node:url'

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  },
  server: {
    port: 3000,
    proxy: {
      '/api/resume': {
        target: 'http://localhost:8081',
        changeOrigin: true
      },
      '/api/interview': {
        target: 'http://localhost:8082',
        changeOrigin: true
      },
      '/api/action': {
        target: 'http://localhost:8083',
        changeOrigin: true
      },
      '/api/knowledge': {
        target: 'http://localhost:8084',
        changeOrigin: true
      }
    }
  }
})
