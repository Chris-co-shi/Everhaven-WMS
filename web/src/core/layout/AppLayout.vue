<script setup lang="ts">
import { ref, watch } from 'vue'
import { RouterLink, RouterView, useRoute } from 'vue-router'
import {
  DialogClose,
  DialogContent,
  DialogOverlay,
  DialogPortal,
  DialogRoot,
  DialogTitle,
  DialogTrigger,
} from 'reka-ui'
import ThemeSwitcher from '@/core/layout/EverHavenThemeSwitcher.vue'
import { readNavigationCollapsed, writeNavigationCollapsed } from './navigation-preference'
import './app-layout.css'

const route = useRoute()
const collapsed = ref(readNavigationCollapsed())
const drawerOpen = ref(false)
const navigation = { name: 'system', label: '系统管理' } as const

watch(collapsed, writeNavigationCollapsed)
</script>

<template>
  <div class="app-shell" :class="{ 'app-shell--collapsed': collapsed }">
    <a class="skip-link" href="#workspace">跳到主内容</a>
    <aside class="app-sidebar" aria-label="应用侧栏">
      <RouterLink :to="{ name: navigation.name }" class="app-brand" aria-label="EverHaven WMS">
        <span class="app-brand__mark" aria-hidden="true">E</span>
        <strong class="app-brand__copy">EverHaven WMS</strong>
      </RouterLink>

      <nav id="main-navigation" class="app-sidebar__navigation" aria-label="主导航">
        <RouterLink
          :to="{ name: navigation.name }"
          class="app-nav__link"
          :aria-label="navigation.label"
          :title="navigation.label"
        >
          <span class="app-nav__icon" aria-hidden="true"
            ><i v-for="cell in 4" :key="cell"></i
          ></span>
          <span class="app-nav__label">{{ navigation.label }}</span>
        </RouterLink>
      </nav>

      <div class="app-sidebar__footer">
        <button
          type="button"
          class="app-sidebar__toggle"
          :aria-label="collapsed ? '展开导航' : '折叠导航'"
          :title="collapsed ? '展开导航' : '折叠导航'"
          :aria-expanded="!collapsed"
          aria-controls="main-navigation"
          @click="collapsed = !collapsed"
        >
          <span class="app-panel-icon" aria-hidden="true"></span>
          <span class="app-sidebar__toggle-label">{{ collapsed ? '展开导航' : '折叠导航' }}</span>
        </button>
      </div>
    </aside>

    <div class="app-workspace">
      <header class="app-header">
        <div class="app-header__leading">
          <DialogRoot v-model:open="drawerOpen">
            <DialogTrigger class="app-icon-button app-mobile-trigger" aria-label="打开主导航">
              <span class="app-panel-icon" aria-hidden="true"></span>
            </DialogTrigger>
            <DialogPortal>
              <DialogOverlay class="app-drawer-overlay" />
              <DialogContent class="app-drawer" :aria-describedby="undefined">
                <div class="app-drawer__header">
                  <DialogTitle>主导航</DialogTitle>
                  <DialogClose class="app-icon-button" aria-label="关闭主导航">×</DialogClose>
                </div>
                <nav aria-label="主导航">
                  <RouterLink
                    :to="{ name: navigation.name }"
                    class="app-nav__link"
                    @click="drawerOpen = false"
                  >
                    {{ navigation.label }}
                  </RouterLink>
                </nav>
              </DialogContent>
            </DialogPortal>
          </DialogRoot>
          <strong class="app-header__title">{{ route.meta.title }}</strong>
        </div>
        <ThemeSwitcher />
      </header>

      <main id="workspace" class="app-content" tabindex="-1">
        <RouterView />
      </main>
    </div>
  </div>
</template>
