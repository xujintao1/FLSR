import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': '/src'
    }
  },
  server: {
    host: '0.0.0.0',
    port: 7501,
    proxy: {
      '/api': {
        target: 'http://localhost:7502',
        changeOrigin: true
      }
    }
  }
})
