import { ref, watch } from 'vue'
import type { QueryClient } from '@tanstack/vue-query'
import { publicResource } from '@/shared/api'
import { useAuthSessionStore } from '@/shared/auth'
import {
  loadLocale,
  refreshLocaleCatalog,
  refreshLocaleResources,
  resetLocaleResources,
  startupLanguage,
} from '@/shared/i18n'
import { applyPreferredTheme, readStoredPreference } from '@/shared/styles'
import { applyPreferences, clearPreferences, personalPreferencesQuery } from '@/shared/preferences'

type State = 'loading' | 'ready' | 'preferences-error' | 'resources-error'
export const runtimeState = ref<State>('loading')
let restart: () => Promise<void>

export function retryRuntime() {
  return restart()
}

export function connectRuntime(queryClient: QueryClient) {
  const session = useAuthSessionStore()
  let controller = new AbortController()
  let lastRefresh = 0

  restart = async () => {
    controller.abort()
    controller = new AbortController()
    const signal = controller.signal
    const authenticated = session.status === 'ready'
    runtimeState.value = 'loading'
    resetLocaleResources(authenticated ? 'application' : 'bootstrap')
    clearPreferences()
    const theme = readStoredPreference()
    applyPreferredTheme(theme ?? 'system', true)
    const directory = refreshLocaleCatalog(signal).then(
      () => true,
      () => false,
    )
    let failed: State = 'preferences-error'
    try {
      if (authenticated) {
        const user = await queryClient.fetchQuery(personalPreferencesQuery)
        signal.throwIfAborted()
        failed = 'resources-error'
        if (!(await directory)) throw new Error('locale directory')
        await applyPreferences(user.effective, signal)
      } else {
        const defaults = await publicResource('/system/preferences/startup', { signal })
        if (!theme) applyPreferredTheme(defaults.theme)
        failed = 'resources-error'
        if (!(await directory)) throw new Error('locale directory')
        signal.throwIfAborted()
        await loadLocale(startupLanguage() ?? defaults.locale)
      }
      if (!signal.aborted) {
        runtimeState.value = 'ready'
        lastRefresh = Date.now()
      }
    } catch {
      if (!signal.aborted) runtimeState.value = failed
    }
  }

  watch(
    () => session.generation,
    () => queryClient.clear(),
    { flush: 'sync' },
  )
  watch(
    () => (session.status === 'ready' ? session.generation : null),
    () => void restart(),
    {
      immediate: true,
    },
  )

  const revalidate = () => {
    if (
      document.visibilityState !== 'visible' ||
      runtimeState.value !== 'ready' ||
      Date.now() - lastRefresh < 30_000
    )
      return
    lastRefresh = Date.now()
    void refreshLocaleResources()
  }
  document.addEventListener('visibilitychange', revalidate)
  window.addEventListener('focus', revalidate)
}
