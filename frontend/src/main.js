import { createSSRApp } from 'vue'
// #ifdef H5
import { ElOption, ElSelect } from 'element-plus'
import 'element-plus/es/components/select/style/css'
// #endif
import WebPageShell from './components/WebPageShell.vue'
import './styles/theme.scss'
import App from './App.vue'

export function createApp() {
  const app = createSSRApp(App)
  app.component('WebPageShell', WebPageShell)
  // #ifdef H5
  app.component('ElSelect', ElSelect)
  app.component('ElOption', ElOption)
  // #endif
  return { app }
}
