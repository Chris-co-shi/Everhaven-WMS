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
import { RouterLink } from 'vue-router'
import { useLocale } from '@/shared/i18n'
import type { NavigationNode } from './navigation-tree'

defineProps<{ nodes: NavigationNode[] }>()
const emit = defineEmits<{ navigate: [] }>()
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
      <details v-else open>
        <summary class="app-nav__link" :aria-label="t(node.messageKey)" :title="t(node.messageKey)">
          <component :is="icons.get(node.icon ?? '') ?? Folder" :size="16" aria-hidden="true" />
          <span class="app-nav__label">{{ t(node.messageKey) }}</span>
          <ChevronDown class="app-nav__chevron" :size="14" aria-hidden="true" />
        </summary>
        <AppNavigation :nodes="node.children" @navigate="emit('navigate')" />
      </details>
    </li>
  </ul>
</template>
