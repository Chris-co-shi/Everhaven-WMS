import '@/shared/styles/index.css'
import '@/shared/ui/ui.css'
import { createApp } from 'vue'
import { createPinia } from 'pinia'
import { QueryClient, VueQueryPlugin } from '@tanstack/vue-query'
import { initializeSession } from '@/shared/api'
import { initializeTheme } from '@/shared/styles'
import { i18n } from '@/shared/i18n'
import App from './App.vue'
import { reportDiagnostic } from '@/shared/lib/diagnostics'
import { connectRuntime } from './runtime'
import router from './router'

initializeTheme()
const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } })
const app = createApp(App).use(createPinia()).use(i18n).use(VueQueryPlugin, { queryClient })
app.config.errorHandler = () => reportDiagnostic('vue-error')
window.addEventListener('error', () => reportDiagnostic('window-error'))
window.addEventListener('unhandledrejection', () => reportDiagnostic('unhandled-rejection'))
window.addEventListener('vite:preloadError', () => reportDiagnostic('chunk-load-error'))
connectRuntime(queryClient)
app.use(router).mount('#app')
void initializeSession()
