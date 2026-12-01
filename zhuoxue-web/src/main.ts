import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'

import App from './App.vue'
import router from './router'
import './styles/main.css'

const app = createApp(App)

// ① 先装 Pinia：路由守卫里要用 store，必须早于 router
app.use(createPinia())

// ② 再装路由
app.use(router)

// ③ Element Plus：中文语言包 + 全量注册
app.use(ElementPlus, { locale: zhCn })

// ④ 图标是独立包，要手动全局注册（模板里写 <el-icon><Plus /></el-icon>）
for (const [name, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(name, component)
}

app.mount('#app')