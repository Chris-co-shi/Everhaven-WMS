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
export const languageNotice = ref<'fallback' | 'restored' | null>(null)
let restart: () => Promise<void>

export function retryRuntime() {
  return restart()
}

export function connectRuntime(queryClient: QueryClient) {
  const session = useAuthSessionStore()
  let controller = new AbortController()
  let lastRefresh = 0
  let lastPreferredLocale: string | null = null
  let lastEffectiveLocale: string | null = null

  function applyLanguageNotice(
    selected: string | null | undefined,
    effective: string | null | undefined,
  ) {
    if (selected && selected !== effective) languageNotice.value = 'fallback'
    else if (selected && selected === lastPreferredLocale && languageNotice.value === 'fallback') {
      languageNotice.value = 'restored'
    } else {
      languageNotice.value = null
    }
    lastPreferredLocale = selected ?? null
    lastEffectiveLocale = effective ?? null
  }

  restart = async () => {
    controller.abort()
    controller = new AbortController()
    const signal = controller.signal
    const authenticated = session.status === 'ready'
    runtimeState.value = 'loading'
    languageNotice.value = null
    lastPreferredLocale = null
    lastEffectiveLocale = null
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
        applyLanguageNotice(user.overrides.locale, user.effective.locale)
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
    () => [session.generation, session.authorizationRevision],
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
    const generation = session.generation
    const signal = controller.signal
    if (session.status !== 'ready') {
      void refreshLocaleResources()
      return
    }
    void queryClient
      .fetchQuery({ ...personalPreferencesQuery, staleTime: 0 })
      .then(async (user) => {
        if (signal.aborted || session.generation !== generation) return
        await refreshLocaleResources()
        if (signal.aborted || session.generation !== generation) return
        if (user.effective.locale && user.effective.locale !== lastEffectiveLocale) {
          await loadLocale(user.effective.locale)
        }
        if (!signal.aborted) applyLanguageNotice(user.overrides.locale, user.effective.locale)
      })
      .catch(() => undefined)
  }
  document.addEventListener('visibilitychange', revalidate)
  window.addEventListener('focus', revalidate)
}
