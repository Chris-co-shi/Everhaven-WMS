import '@/core/design/index.css'
import '@/core/ui/ui.css'
import { createApp } from 'vue'
import { createPinia } from 'pinia'
import { useAuthSessionStore } from '@/core/auth/session'
import { initializeTheme } from '@/core/design/theme-preference'
import { i18n, initializeLocale } from '@/core/i18n/locale'
import App from './App.vue'
import router from './router'

initializeTheme()
const app = createApp(App).use(createPinia()).use(i18n)
useAuthSessionStore().restore()
initializeLocale()
app.use(router).mount('#app')
