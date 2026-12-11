import { watchEffect } from 'vue'
import { until } from '@vueuse/core'
import { createRouter, createWebHistory } from 'vue-router'
import NotFoundPage from './layouts/NotFoundPage.vue'
import { translate } from '@/shared/i18n'
import { useAuthSessionStore } from '@/shared/auth'

declare module 'vue-router' {
  interface RouteMeta {
    titleKey?: string
    public?: boolean
    menu?: boolean
    permission?: string
  }
}

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/sign-in',
      component: () => import('./layouts/AuthLayout.vue'),
      children: [
        {
          path: '',
          name: 'sign-in',
          component: () => import('@/pages/sign-in').then((page) => page.SignInPage),
          meta: { titleKey: 'navigation.signIn', public: true },
        },
      ],
    },
    {
      path: '/',
      component: () => import('./layouts/AppLayout.vue'),
      children: [
        {
          path: '',
          name: 'home',
          component: () => import('@/pages/system').then((page) => page.SystemPage),
          meta: { titleKey: 'navigation.no-entry' },
        },
        // 保留已发布的旧地址，不再进入没有工作内容的系统概览。
        { path: 'system', name: 'system', redirect: { name: 'home' } },
        {
          path: 'system/languages',
          name: 'languages',
          component: () =>
            import('@/pages/i18n-management').then((page) => page.LocaleManagementPage),
          meta: { titleKey: 'navigation.languages', menu: true },
        },
        {
          path: 'system/messages',
          name: 'messages',
          component: () =>
            import('@/pages/i18n-management').then((page) => page.MessageManagementPage),
          meta: { titleKey: 'navigation.messages', menu: true },
        },
        {
          path: 'system/menus',
          name: 'menus',
          component: () =>
            import('@/pages/menu-management').then((page) => page.MenuManagementPage),
          meta: { titleKey: 'navigation.menus', menu: true, permission: 'system:menu:manage' },
        },
        {
          path: 'preferences',
          name: 'preferences',
          component: () => import('@/pages/settings').then((page) => page.PreferencesPage),
          meta: { titleKey: 'navigation.preferences', menu: true },
        },
        {
          path: 'system/preferences',
          name: 'preferences-defaults',
          component: () => import('@/pages/settings').then((page) => page.PreferencesPage),
          props: { system: true },
          meta: {
            titleKey: 'navigation.preferences-defaults',
            menu: true,
            permission: 'system:preferences:manage',
          },
        },
        {
          path: 'masterdata/uom-categories',
          name: 'uom-categories',
          component: () => import('@/pages/uom-categories').then((page) => page.UomCategoriesPage),
          meta: { titleKey: 'navigation.uom-categories', menu: true },
        },
        {
          path: ':pathMatch(.*)*',
          component: NotFoundPage,
          meta: { titleKey: 'navigation.notFound' },
        },
      ],
    },
  ],
})

router.beforeEach(async (to) => {
  if (to.meta.public) return
  const session = useAuthSessionStore()
  // 首次会话判定完成后再下载受保护页面的异步模块。
  await until(() => session.status).not.toBe('initializing')
  if (session.status === 'anonymous' || session.status === 'expired') {
    return { name: 'sign-in', query: to.meta.menu ? { to: String(to.name) } : {} }
  }
})

watchEffect(() => {
  const key = router.currentRoute.value.meta.titleKey
  document.title = key ? `${translate(key)} · EverHaven WMS` : 'EverHaven WMS'
})

export default router
