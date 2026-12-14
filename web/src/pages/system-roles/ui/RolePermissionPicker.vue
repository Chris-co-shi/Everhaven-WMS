<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useLocale } from '@/shared/i18n'
import { EverHavenButton, EverHavenCheckbox } from '@/shared/ui'
import { EverHavenCrudPagination, EverHavenCrudSearch } from '@/shared/ui/management'
import { permissionDisplay, type RolePermission } from '../model/permission-catalog'

const props = defineProps<{ permissions: RolePermission[]; disabled: boolean }>()
const selected = defineModel<string[]>({ required: true })
const { t } = useLocale()
const search = ref('')
const activeModule = ref('')
const compactView = ref<'browse' | 'selected'>('browse')
const page = ref(1)
const selectedPage = ref(1)
const pageSize = 20
const selectedSet = computed(() => new Set(selected.value))
const catalog = computed(() =>
  props.permissions
    .filter((permission) => permission.apiAssignable)
    .map((permission) => ({
      ...permission,
      ...permissionDisplay(permission.code),
    })),
)
const names = computed(() => new Map(props.permissions.map(({ code, name }) => [code, name])))
const modules = computed(() => [...new Set(catalog.value.map(({ module }) => module))])
const matches = computed(() => {
  const keyword = search.value.trim().toLowerCase()
  return catalog.value.filter(
    (permission) =>
      (!activeModule.value || permission.module === activeModule.value) &&
      (!keyword ||
        [
          permission.name,
          permission.code,
          t('system.role.module.' + permission.module),
          permission.object ? t(permission.object) : '',
        ].some((value) => value.toLowerCase().includes(keyword))),
  )
})
const pages = computed(() => Math.max(1, Math.ceil(matches.value.length / pageSize)))
const selectedPages = computed(() => Math.max(1, Math.ceil(selected.value.length / pageSize)))
const visible = computed(() =>
  matches.value.slice((page.value - 1) * pageSize, page.value * pageSize),
)
const visibleSelected = computed(() =>
  selected.value.slice((selectedPage.value - 1) * pageSize, selectedPage.value * pageSize),
)
watch([search, activeModule], () => (page.value = 1), { flush: 'sync' })
watch(pages, (count) => (page.value = Math.min(page.value, count)))
watch(selectedPages, (count) => (selectedPage.value = Math.min(selectedPage.value, count)))

function choose(code: string, checked: boolean) {
  if (props.disabled) return
  const next = new Set(selected.value)
  if (checked) next.add(code)
  else next.delete(code)
  selected.value = [...next]
}
</script>

<template>
  <div class="role-permission-picker">
    <div class="role-permission-picker__view-switch">
      <EverHavenButton
        variant="outline"
        :aria-pressed="compactView === 'browse'"
        @click="compactView = 'browse'"
        >{{ t('system.role.available') }}</EverHavenButton
      >
      <EverHavenButton
        variant="outline"
        :aria-pressed="compactView === 'selected'"
        @click="compactView = 'selected'"
        >{{ t('system.role.selectedcount', [selected.length]) }}</EverHavenButton
      >
    </div>
    <div class="role-permission-picker__panels">
      <nav
        class="min-w-0 rounded-lg border border-border bg-card p-3"
        :class="{ 'role-permission-picker__inactive-view': compactView === 'selected' }"
        :aria-label="t('system.role.permissionmodules')"
      >
        <h3 class="mb-2 px-2 font-medium">{{ t('system.role.permissionmodules') }}</h3>
        <div class="role-permission-picker__modules">
          <EverHavenButton
            v-for="module in ['', ...modules]"
            :key="module"
            class="role-permission-picker__module"
            variant="ghost"
            :aria-pressed="activeModule === module"
            @click="activeModule = module"
            >{{
              t(module ? 'system.role.module.' + module : 'system.role.allpermissions')
            }}</EverHavenButton
          >
        </div>
      </nav>

      <section
        class="min-w-0 rounded-lg border border-border bg-card"
        :class="{ 'role-permission-picker__inactive-view': compactView === 'selected' }"
        aria-labelledby="role-available-heading"
      >
        <header class="grid gap-3 border-b border-border p-4">
          <h3 id="role-available-heading" class="font-medium">{{ t('system.role.available') }}</h3>
          <EverHavenCrudSearch
            v-model="search"
            class="role-permission-picker__search"
            :label="t('system.role.searchpermissions')"
          />
        </header>
        <p v-if="!visible.length" class="p-4 text-muted-foreground">
          {{ t('system.role.nomatches') }}
        </p>
        <ul v-else class="divide-y divide-border">
          <li v-for="(permission, index) in visible" :key="permission.code" class="flex gap-3 p-4">
            <EverHavenCheckbox
              :id="'role-permission-' + index"
              :model-value="selectedSet.has(permission.code)"
              :disabled="disabled"
              :aria-describedby="
                permission.description ? 'role-permission-note-' + index : undefined
              "
              @update:model-value="choose(permission.code, $event)"
            />
            <div class="min-w-0">
              <label
                :for="'role-permission-' + index"
                class="cursor-pointer break-words font-medium"
              >
                {{ permission.name }}
              </label>
              <p class="mt-1 break-words text-sm text-muted-foreground">
                {{ t('system.role.module.' + permission.module) }}
                <template v-if="permission.object"> · {{ t(permission.object) }}</template>
              </p>
              <p
                v-if="permission.description"
                :id="'role-permission-note-' + index"
                class="mt-1 text-sm"
              >
                {{ t(permission.description) }}
              </p>
            </div>
          </li>
        </ul>
        <EverHavenCrudPagination
          v-if="pages > 1"
          v-model="page"
          :pages="pages"
          :summary="t('system.role.pagesummary', [page, pages, matches.length])"
          :previous-label="t('common.previous')"
          :next-label="t('common.next')"
        />
      </section>

      <section
        class="min-w-0 rounded-lg border border-border bg-card"
        :class="{ 'role-permission-picker__inactive-view': compactView === 'browse' }"
        aria-labelledby="role-selected-heading"
      >
        <h3
          id="role-selected-heading"
          class="border-b border-border p-4 font-medium"
          aria-live="polite"
        >
          {{ t('system.role.selectedcount', [selected.length]) }}
        </h3>
        <p v-if="!selected.length" class="p-4 text-sm text-muted-foreground">
          {{ t('system.role.noselection') }}
        </p>
        <ul v-else class="divide-y divide-border">
          <li
            v-for="code in visibleSelected"
            :key="code"
            class="flex items-start justify-between gap-1 px-3 py-2"
          >
            <span class="min-w-0 break-words py-1">{{ names.get(code) ?? code }}</span>
            <EverHavenButton
              variant="ghost"
              :disabled="disabled"
              :aria-label="t('system.role.removepermission', [names.get(code) ?? code])"
              @click="choose(code, false)"
              >{{ t('system.role.remove') }}</EverHavenButton
            >
          </li>
        </ul>
        <EverHavenCrudPagination
          v-if="selectedPages > 1"
          v-model="selectedPage"
          :pages="selectedPages"
          :summary="t('system.role.pagesummary', [selectedPage, selectedPages, selected.length])"
          :previous-label="t('common.previous')"
          :next-label="t('common.next')"
        />
      </section>
    </div>
  </div>
</template>

<style scoped>
.role-permission-picker {
  container: role-permissions / inline-size;
  display: grid;
  min-width: 0;
  gap: var(--everhaven-space-3);
}

.role-permission-picker__view-switch,
.role-permission-picker__modules {
  display: flex;
  flex-wrap: wrap;
  gap: var(--everhaven-space-1);
}

.role-permission-picker__panels {
  display: grid;
  min-width: 0;
  align-items: start;
  gap: var(--everhaven-space-4);
}

.role-permission-picker__inactive-view {
  display: none;
}

.role-permission-picker__module.everhaven-ui-button {
  min-width: 0;
  max-width: 100%;
  justify-content: start;
  padding-block: var(--everhaven-space-2);
  padding-inline: var(--everhaven-space-3);
  color: var(--everhaven-color-text-primary);
  text-align: start;
  white-space: normal;
  overflow-wrap: anywhere;
}

.role-permission-picker__module.everhaven-ui-button[aria-pressed='true'] {
  background: color-mix(in srgb, var(--everhaven-color-brand) 12%, transparent);
  color: var(--everhaven-color-brand);
  box-shadow: inset 2px 0 var(--everhaven-color-brand);
}

.role-permission-picker__search.everhaven-crud-search {
  width: min(100%, 32rem);
}

@container role-permissions (min-width: 62rem) {
  .role-permission-picker__panels {
    grid-template-columns: minmax(11.5rem, 14rem) minmax(0, 1fr) minmax(13rem, 16rem);
  }

  .role-permission-picker__modules {
    display: grid;
    grid-template-columns: minmax(0, 1fr);
  }

  .role-permission-picker__view-switch {
    display: none;
  }

  .role-permission-picker__inactive-view {
    display: block;
  }
}
</style>
