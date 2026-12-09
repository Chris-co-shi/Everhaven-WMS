import { watchEffect } from 'vue'
import { createRouter, createWebHistory } from 'vue-router'
import AppLayout from '@/core/layout/AppLayout.vue'
import NotFoundPage from '@/core/layout/NotFoundPage.vue'
import { translate } from '@/core/i18n/locale'
import { useAuthSessionStore } from '@/core/auth/session'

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
      component: () => import('@/core/layout/AuthLayout.vue'),
      children: [
        {
          path: '',
          name: 'sign-in',
          component: () => import('@/modules/auth/SignInPage.vue'),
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
          component: () => import('@/modules/system/SystemPage.vue'),
          meta: { titleKey: 'navigation.system' },
        },
        {
          path: 'system/languages',
          name: 'languages',
          component: () => import('@/modules/system/i18n/LocaleManagementPage.vue'),
          meta: { titleKey: 'navigation.languages', requiresSession: true },
        },
        {
          path: 'system/messages',
          name: 'messages',
          component: () => import('@/modules/system/i18n/MessageManagementPage.vue'),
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
