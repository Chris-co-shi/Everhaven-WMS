import { apiRequest } from '@/core/http/client'
import type { SupportedLocaleInfo } from '@/core/i18n/locale'

export interface LocaleRecord extends SupportedLocaleInfo {
  id: string
  version: number
}

export type LocaleFields = Pick<
  LocaleRecord,
  'displayName' | 'nativeName' | 'enabled' | 'defaultLocale' | 'sortOrder'
>

export interface MessageSummary {
  messageKey: string
  context: string | null
  enabled: boolean
  version: number
}

export interface MessageDetail extends MessageSummary {
  translations: { localeCode: string; messageText: string }[]
}

export type MessageFields = Pick<MessageSummary, 'context' | 'enabled'>

const locales = '/i18n/locales'
const messages = '/i18n/messages'
const localePath = (id: string) => `${locales}/${encodeURIComponent(id)}`
const messagePath = (key: string) => `${messages}/${encodeURIComponent(key)}`
const translationPath = (key: string, locale: string) =>
  `${messagePath(key)}/translations/${encodeURIComponent(locale)}`

export const localeApi = {
  list: (signal?: AbortSignal) => apiRequest<LocaleRecord[]>({ url: locales, signal }),
  get: (id: string) => apiRequest<LocaleRecord>({ url: localePath(id) }),
  create: (data: LocaleFields & { localeCode: string }) =>
    apiRequest<LocaleRecord>({ url: locales, method: 'POST', data }),
  update: (id: string, expectedVersion: number, fields: LocaleFields) =>
    apiRequest<LocaleRecord>({
      url: localePath(id),
      method: 'PUT',
      data: { ...fields, expectedVersion },
    }),
  delete: (id: string, expectedVersion: number) =>
    apiRequest<null>({ url: localePath(id), method: 'DELETE', params: { expectedVersion } }),
}

export const messageApi = {
  list: (signal?: AbortSignal) => apiRequest<MessageSummary[]>({ url: messages, signal }),
  get: (key: string) => apiRequest<MessageDetail>({ url: messagePath(key) }),
  create: (data: MessageFields & { messageKey: string }) =>
    apiRequest<MessageDetail>({ url: messages, method: 'POST', data }),
  update: (key: string, expectedVersion: number, fields: MessageFields) =>
    apiRequest<MessageDetail>({
      url: messagePath(key),
      method: 'PUT',
      data: { ...fields, expectedVersion },
    }),
  saveTranslation: (key: string, locale: string, messageText: string, expectedVersion: number) =>
    apiRequest<MessageDetail>({
      url: translationPath(key, locale),
      method: 'PUT',
      data: { messageText, expectedVersion },
    }),
  duplicates: (key: string, locale: string, messageText: string) =>
    apiRequest<string[]>({
      url: `${translationPath(key, locale)}/duplicates`,
      method: 'POST',
      data: { messageText },
    }),
}
