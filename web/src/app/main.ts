import '@/shared/styles/index.css'
import '@/shared/ui/ui.css'
import { createApp, watch } from 'vue'
import { createPinia } from 'pinia'
import { QueryClient, VueQueryPlugin } from '@tanstack/vue-query'
import { initializeSession } from '@/shared/api'
import { useAuthSessionStore } from '@/shared/auth'
import { initializeTheme } from '@/shared/styles'
import { i18n, initializeLocale } from '@/shared/i18n'
import App from './App.vue'
import router from './router'

initializeTheme()
const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } })
const app = createApp(App).use(createPinia()).use(i18n).use(VueQueryPlugin, { queryClient })
const session = useAuthSessionStore()
watch(
  () => session.generation,
  () => queryClient.clear(),
  { flush: 'sync' },
)
initializeLocale()
app.use(router).mount('#app')
void initializeSession()
