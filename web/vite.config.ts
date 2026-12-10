import { fileURLToPath, URL } from 'node:url'
import tailwindcss from '@tailwindcss/vite'
import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueDevTools from 'vite-plugin-vue-devtools'

// https://vite.dev/config/
export default defineConfig(({ command, mode }) => {
  const env = loadEnv(mode, process.cwd(), 'WMS_API_')
  return {
    server: {
      proxy: {
        '/api': {
          target: env.WMS_API_TARGET || 'http://127.0.0.1:1900',
          changeOrigin: true,
          rewrite: (url) => url.replace(/^\/api(?=\/|$)/, ''),
        },
      },
    },
    plugins: [vue(), tailwindcss(), ...(command === 'serve' ? [vueDevTools()] : [])],
    build: { sourcemap: false },
    resolve: {
      alias: {
        '@': fileURLToPath(new URL('./src', import.meta.url)),
      },
    },
  }
})
