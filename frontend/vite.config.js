import vue from '@vitejs/plugin-vue'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [vue()],
  test: {
    environment: 'jsdom'
  },
  build: {
    rollupOptions: {
      output: {
        // 公共依赖拆包：利用浏览器缓存，避免重复打包
        manualChunks(id) {
          if (!id.includes('node_modules')) return
          if (id.includes('element-plus')) return 'element-plus'
          if (id.includes('axios')) return 'axios'
          return 'vue-vendor'
        }
      }
    }
  }
})
