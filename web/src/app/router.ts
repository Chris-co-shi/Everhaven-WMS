import { watchEffect } from 'vue'
import { createRouter, createWebHistory } from 'vue-router'
import AppLayout from './layouts/AppLayout.vue'
import NotFoundPage from './layouts/NotFoundPage.vue'
import { translate } from '@/shared/i18n'
import { useAuthSessionStore } from '@/shared/auth'

declare module 'vue-router' {
  interface RouteMeta {
    titleKey?: string
    requiresSession?: boolean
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
          meta: { titleKey: 'navigation.signIn' },
        },
      ],
    },
    {
      path: '/',
      component: AppLayout,
      children: [
        { path: '', redirect: { name: 'system' } },
        {
          path: 'system',
          name: 'system',
          component: () => import('@/pages/system').then((page) => page.SystemPage),
          meta: { titleKey: 'navigation.system' },
        },
        {
          path: 'system/languages',
          name: 'languages',
          component: () =>
            import('@/pages/i18n-management').then((page) => page.LocaleManagementPage),
          meta: { titleKey: 'navigation.languages', requiresSession: true },
        },
        {
          path: 'system/messages',
          name: 'messages',
          component: () =>
            import('@/pages/i18n-management').then((page) => page.MessageManagementPage),
          meta: { titleKey: 'navigation.messages', requiresSession: true },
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

router.beforeEach((to) => {
  if (to.meta.requiresSession && !useAuthSessionStore().getSession())
    return { name: 'sign-in', query: { to: String(to.name) } }
})

watchEffect(() => {
  const key = router.currentRoute.value.meta.titleKey
  document.title = key ? `${translate(key)} · EverHaven WMS` : 'EverHaven WMS'
})

export default router
