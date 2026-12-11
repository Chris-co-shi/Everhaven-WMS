<script setup lang="ts">
import {
  ChevronDown,
  Folder,
  Globe,
  LayoutGrid,
  ListTree,
  MessagesSquare,
  Ruler,
  SlidersHorizontal,
} from '@lucide/vue'
import { computed, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { useLocale } from '@/shared/i18n'
import { navigationPath, type NavigationNode } from './navigation-tree'

const props = defineProps<{ nodes: NavigationNode[]; iconOnly?: boolean }>()
const emit = defineEmits<{ navigate: []; reveal: [] }>()
const route = useRoute()
const expanded = ref<Record<string, boolean>>({})
const active = computed(() => navigationPath(props.nodes, route.name).map((node) => node.id))

function isOpen(node: NavigationNode) {
  return expanded.value[node.id] ?? true
}

function toggle(node: NavigationNode) {
  if (props.iconOnly) {
    expanded.value[node.id] = true
    emit('reveal')
  } else {
    expanded.value[node.id] = !isOpen(node)
  }
}

// 路由刷新、浏览器前进后退和新菜单数据均恢复当前路径的祖先。
watch(
  active,
  (ids) => {
    for (const id of ids) expanded.value[id] = true
  },
  { immediate: true },
)
const { t } = useLocale()
const icons = new Map([
  ['grid', LayoutGrid],
  ['folder', Folder],
  ['languages', Globe],
  ['messages', MessagesSquare],
  ['menu', ListTree],
  ['preferences-defaults', SlidersHorizontal],
  ['uom-categories', Ruler],
])
</script>

<template>
  <ul class="app-nav__list">
    <li v-for="node in nodes" :key="node.id">
      <RouterLink
        v-if="node.routeName"
        :to="{ name: node.routeName }"
        class="app-nav__link"
        :aria-label="t(node.messageKey)"
        :title="t(node.messageKey)"
        @click="emit('navigate')"
      >
        <component
          :is="icons.get(node.routeName) ?? icons.get(node.icon ?? '') ?? LayoutGrid"
          :size="16"
          aria-hidden="true"
        />
        <span class="app-nav__label">{{ t(node.messageKey) }}</span>
      </RouterLink>
      <template v-else>
        <button
          type="button"
          class="app-nav__link app-nav__group"
          :class="{ 'app-nav__group--active': active.includes(node.id) }"
          :aria-expanded="isOpen(node)"
          :aria-label="t(node.messageKey)"
          :title="t(node.messageKey)"
          @click="toggle(node)"
        >
          <component :is="icons.get(node.icon ?? '') ?? Folder" :size="16" aria-hidden="true" />
          <span class="app-nav__label">{{ t(node.messageKey) }}</span>
          <ChevronDown class="app-nav__chevron" :size="14" aria-hidden="true" />
        </button>
        <AppNavigation
          v-if="isOpen(node)"
          :nodes="node.children"
          :icon-only="iconOnly"
          @navigate="emit('navigate')"
          @reveal="emit('reveal')"
        />
      </template>
    </li>
  </ul>
</template>
