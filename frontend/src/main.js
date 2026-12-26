import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import router from './router'
import 'element-plus/dist/index.css'
import './style.css'

// Element Plus 按需引入：只注册实际用到的组件，避免全量打包
import {
  ElAlert, ElButton, ElCard, ElCol, ElDialog, ElDivider, ElEmpty,
  ElForm, ElFormItem, ElImage, ElInput, ElInputNumber, ElOption,
  ElPagination, ElRate, ElRow, ElSelect, ElSwitch, ElTabPane,
  ElTable, ElTableColumn, ElTabs, ElTag, ElTimeline, ElTimelineItem,
  ElUpload
} from 'element-plus'

const app = createApp(App)
app.use(createPinia())
app.use(router)

const components = [
  ElAlert, ElButton, ElCard, ElCol, ElDialog, ElDivider, ElEmpty,
  ElForm, ElFormItem, ElImage, ElInput, ElInputNumber, ElOption,
  ElPagination, ElRate, ElRow, ElSelect, ElSwitch, ElTabPane,
  ElTable, ElTableColumn, ElTabs, ElTag, ElTimeline, ElTimelineItem,
  ElUpload
]
components.forEach((c) => app.component(c.name, c))

app.mount('#app')
