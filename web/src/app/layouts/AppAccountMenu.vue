<script setup lang="ts">
import { computed } from 'vue'
import {
  Check,
  ChevronDown,
  ChevronRight,
  Globe,
  LogOut,
  Palette,
  Settings,
  UserRound,
} from '@lucide/vue'
import {
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuItemIndicator,
  DropdownMenuPortal,
  DropdownMenuRadioGroup,
  DropdownMenuRadioItem,
  DropdownMenuRoot,
  DropdownMenuSeparator,
  DropdownMenuSub,
  DropdownMenuSubContent,
  DropdownMenuSubTrigger,
  DropdownMenuTrigger,
} from 'reka-ui'
import { RouterLink } from 'vue-router'
import { signOut } from '@/shared/api'
import { useLocale } from '@/shared/i18n'
import { setTemporaryTheme, useTheme } from '@/shared/styles'

defineProps<{ displayName: string }>()

const { locale, setLocale, supportedLocales, t } = useLocale()
const { preference } = useTheme()
const themes = ['light', 'dark', 'system'] as const
const currentLanguage = computed(
  () =>
    supportedLocales.value.find((option) => option.localeCode === locale.value)?.nativeName ??
    locale.value,
)

function changeTheme(value: unknown) {
  const theme = themes.find((option) => option === value)
  if (theme) setTemporaryTheme(theme)
}

function logout() {
  // 会话协调器在登录页显示服务端撤销结果。
  return signOut().catch(() => undefined)
}
</script>

<template>
  <DropdownMenuRoot>
    <DropdownMenuTrigger class="account-menu__trigger" :title="displayName">
      <span class="account-menu__avatar"><UserRound :size="16" aria-hidden="true" /></span>
      <span class="account-menu__name">{{ displayName }}</span>
      <ChevronDown :size="16" :stroke-width="1.75" aria-hidden="true" />
    </DropdownMenuTrigger>
    <DropdownMenuPortal>
      <DropdownMenuContent
        class="account-menu__surface"
        align="end"
        :side-offset="6"
        :collision-padding="12"
      >
        <DropdownMenuItem class="account-menu__item" as-child>
          <RouterLink :to="{ name: 'account' }">
            <UserRound :size="16" aria-hidden="true" />
            <span>{{ t('navigation.account') }}</span>
          </RouterLink>
        </DropdownMenuItem>
        <DropdownMenuItem class="account-menu__item" as-child>
          <RouterLink :to="{ name: 'preferences' }">
            <Settings :size="16" aria-hidden="true" />
            <span>{{ t('navigation.preferences') }}</span>
          </RouterLink>
        </DropdownMenuItem>
        <DropdownMenuSub>
          <DropdownMenuSubTrigger class="account-menu__item" data-account="locale">
            <Globe :size="16" aria-hidden="true" />
            <span>{{ t('preferences.locale') }}</span>
            <small :title="currentLanguage">{{ currentLanguage }}</small>
            <ChevronRight :size="14" aria-hidden="true" />
          </DropdownMenuSubTrigger>
          <DropdownMenuPortal>
            <DropdownMenuSubContent
              class="account-menu__surface"
              :side-offset="6"
              :collision-padding="12"
            >
              <DropdownMenuRadioGroup
                :model-value="locale"
                @update:model-value="(value) => typeof value === 'string' && setLocale(value)"
              >
                <DropdownMenuRadioItem
                  v-for="option in supportedLocales"
                  :key="option.localeCode"
                  :value="option.localeCode"
                  class="account-menu__item account-menu__choice"
                >
                  <span :lang="option.localeCode">{{ option.nativeName }}</span>
                  <DropdownMenuItemIndicator
                    ><Check :size="16" aria-hidden="true"
                  /></DropdownMenuItemIndicator>
                </DropdownMenuRadioItem>
              </DropdownMenuRadioGroup>
            </DropdownMenuSubContent>
          </DropdownMenuPortal>
        </DropdownMenuSub>
        <DropdownMenuSub>
          <DropdownMenuSubTrigger class="account-menu__item" data-account="theme">
            <Palette :size="16" aria-hidden="true" />
            <span>{{ t('account.appearance') }}</span>
            <small :title="t(`theme.${preference}`)">{{ t(`theme.${preference}`) }}</small>
            <ChevronRight :size="14" aria-hidden="true" />
          </DropdownMenuSubTrigger>
          <DropdownMenuPortal>
            <DropdownMenuSubContent
              class="account-menu__surface"
              :side-offset="6"
              :collision-padding="12"
            >
              <DropdownMenuRadioGroup :model-value="preference" @update:model-value="changeTheme">
                <DropdownMenuRadioItem
                  v-for="theme in themes"
                  :key="theme"
                  :value="theme"
                  class="account-menu__item account-menu__choice"
                >
                  <span>{{ t(`theme.${theme}`) }}</span>
                  <DropdownMenuItemIndicator
                    ><Check :size="16" aria-hidden="true"
                  /></DropdownMenuItemIndicator>
                </DropdownMenuRadioItem>
              </DropdownMenuRadioGroup>
            </DropdownMenuSubContent>
          </DropdownMenuPortal>
        </DropdownMenuSub>
        <DropdownMenuSeparator class="account-menu__separator" />
        <DropdownMenuItem class="account-menu__item" @select="logout">
          <LogOut :size="16" aria-hidden="true" />
          <span>{{ t('auth.signout') }}</span>
        </DropdownMenuItem>
      </DropdownMenuContent>
    </DropdownMenuPortal>
  </DropdownMenuRoot>
</template>

<style>
.account-menu__trigger {
  display: inline-flex;
  min-width: 0;
  min-height: var(--everhaven-control-height-default);
  max-width: min(15rem, 52vw);
  align-items: center;
  gap: var(--everhaven-space-2);
  padding-inline: var(--everhaven-space-2);
  border-radius: var(--everhaven-radius-control);
  cursor: pointer;
}

.account-menu__trigger:hover,
.account-menu__trigger:active,
.account-menu__trigger[data-state='open'] {
  background: var(--everhaven-color-bg-selected);
}

.account-menu__avatar {
  display: grid;
  width: var(--everhaven-space-6);
  height: var(--everhaven-space-6);
  flex: none;
  place-items: center;
  border-radius: var(--everhaven-radius-round);
  color: var(--everhaven-color-brand);
  background: var(--everhaven-color-bg-selected);
}

.account-menu__name,
.account-menu__item small {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.account-menu__name {
  font-weight: 600;
}

.account-menu__trigger > svg,
.account-menu__item svg {
  flex: none;
  color: var(--everhaven-color-text-secondary);
}

.account-menu__surface {
  z-index: var(--everhaven-z-popover);
  min-width: min(12rem, var(--reka-dropdown-menu-content-available-width, 90vw));
  max-width: min(19rem, var(--reka-dropdown-menu-content-available-width, 90vw));
  max-height: var(--reka-dropdown-menu-content-available-height);
  overflow-y: auto;
  padding: var(--everhaven-space-1);
  border: 1px solid var(--everhaven-color-border);
  border-radius: var(--everhaven-radius-overlay);
  background: var(--everhaven-color-bg-elevated);
  box-shadow: var(--everhaven-shadow-overlay);
}

.account-menu__item {
  display: flex;
  min-height: var(--everhaven-control-height-default);
  align-items: center;
  gap: var(--everhaven-space-2);
  padding: var(--everhaven-space-1) var(--everhaven-space-3);
  border-radius: var(--everhaven-radius-control);
  outline: none;
  cursor: pointer;
}

.account-menu__item > span:first-of-type {
  min-width: 0;
  flex: 1;
  overflow-wrap: anywhere;
}

.account-menu__item small {
  max-width: 8rem;
  color: var(--everhaven-color-text-secondary);
  font-size: var(--everhaven-font-size-xs);
}

.account-menu__item[data-highlighted],
.account-menu__item[data-state='open'] {
  color: var(--everhaven-color-brand);
  background: var(--everhaven-color-bg-selected);
  box-shadow: inset 2px 0 var(--everhaven-color-brand);
}

.account-menu__choice[data-state='checked'] {
  color: var(--everhaven-color-brand);
  font-weight: 600;
}

.account-menu__separator {
  margin: var(--everhaven-space-1) var(--everhaven-space-2);
  border-top: 1px solid var(--everhaven-color-border);
}
</style>
