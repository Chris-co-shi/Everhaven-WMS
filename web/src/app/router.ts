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
          path: 'account',
          name: 'account',
          component: () => import('@/pages/system-account').then((page) => page.SystemAccountPage),
          meta: { titleKey: 'navigation.account' },
        },
        {
          path: 'system/enterprise',
          name: 'enterprise',
          component: () =>
            import('@/pages/enterprise-profile').then((page) => page.EnterpriseProfilePage),
          meta: {
            titleKey: 'navigation.enterprise',
            menu: true,
            permission: 'system:enterprise:read',
          },
        },
        {
          path: 'system/languages',
          name: 'languages',
          component: () =>
            import('@/pages/i18n-management').then((page) => page.LocaleManagementPage),
          meta: { titleKey: 'navigation.languages', menu: true, permission: 'i18n:locale:write' },
        },
        {
          path: 'system/messages',
          name: 'messages',
          component: () =>
            import('@/pages/i18n-management').then((page) => page.MessageManagementPage),
          meta: {
            titleKey: 'navigation.messages',
            menu: true,
            permission: 'i18n:translation:write',
          },
        },
        { path: 'system/menus', redirect: { name: 'home' } },
        {
          path: 'system/users',
          name: 'users',
          component: () => import('@/pages/system-users').then((page) => page.SystemUsersPage),
          meta: { titleKey: 'navigation.users', menu: true, permission: 'auth:user:read' },
        },
        {
          path: 'system/roles',
          name: 'roles',
          component: () => import('@/pages/system-roles').then((page) => page.SystemRolesPage),
          meta: { titleKey: 'navigation.roles', menu: true, permission: 'auth:role:read' },
        },
        {
          path: 'system/roles/new',
          name: 'role-create',
          component: () => import('@/pages/system-roles').then((page) => page.RoleEditorPage),
          meta: { titleKey: 'system.role.create', permission: 'auth:role:read' },
        },
        {
          path: 'system/roles/:roleId/edit',
          name: 'role-edit',
          component: () => import('@/pages/system-roles').then((page) => page.RoleEditorPage),
          props: true,
          meta: { titleKey: 'system.role.edit', permission: 'auth:role:read' },
        },
        {
          path: 'system/sessions',
          name: 'sessions',
          component: () =>
            import('@/pages/security-sessions').then((page) => page.SecuritySessionsPage),
          meta: { titleKey: 'navigation.sessions', menu: true, permission: 'auth:session:read' },
        },
        {
          path: 'system/audit',
          name: 'audit',
          component: () => import('@/pages/security-audit').then((page) => page.SecurityAuditPage),
          meta: { titleKey: 'navigation.audit', menu: true, permission: 'auth:audit:read' },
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
          meta: {
            titleKey: 'masterdata.uom.catalog',
            menu: true,
            permission: 'page:masterdata:units',
          },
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
  await until(() => session.status === 'initializing' || session.status === 'authenticated').toBe(
    false,
  )
  if (session.status === 'anonymous' || session.status === 'expired') {
    return { name: 'sign-in', query: to.meta.menu ? { to: String(to.name) } : {} }
  }
  if (
    to.name === 'uom-categories' &&
    !session.context?.menus.some((entry) => entry.routeName === 'uom-categories')
  ) {
    return { name: 'home' }
  }
  if (session.status === 'ready' && to.meta.permission && !session.can(to.meta.permission)) {
    return { name: 'home' }
  }
})

watchEffect(() => {
  const key = router.currentRoute.value.meta.titleKey
  document.title = key ? `${translate(key)} · EverHaven WMS` : 'EverHaven WMS'
})

export default router
