import { apiRequest, type Input, type Payload } from '@/shared/api'

const locales = '/i18n/locales'
const locale = '/i18n/locales/{id}'
const messages = '/i18n/messages'
const message = '/i18n/messages/{messageKey}'
const translation = '/i18n/messages/{messageKey}/translations/{localeCode}'
const duplicates = '/i18n/messages/{messageKey}/translations/{localeCode}/duplicates'

export type LocaleRecord = Payload<'get', typeof locale>
export type MessageDetail = Payload<'get', typeof message>
export type MessageSummary = Payload<'post', '/i18n/messages/page'>['records'][number]
export type DirectoryQuery = Input<'post', '/i18n/messages/page'>
type LocaleUpdate = Input<'put', typeof locale>
type MessageUpdate = Input<'put', typeof message>

export const localeApi = {
  list: (signal?: AbortSignal) => apiRequest('get', locales, { signal }),
  page: (data: DirectoryQuery, signal: AbortSignal) =>
    apiRequest('post', '/i18n/locales/page', { data, signal }),
  get: (id: string) => apiRequest('get', locale, { path: { id } }),
  create: (data: Input<'post', typeof locales>) => apiRequest('post', locales, { data }),
  update: (
    id: string,
    expectedVersion: LocaleUpdate['expectedVersion'],
    fields: Omit<LocaleUpdate, 'expectedVersion'>,
  ) => apiRequest('put', locale, { path: { id }, data: { ...fields, expectedVersion } }),
  delete: (id: string, expectedVersion: string) =>
    apiRequest('delete', locale, { path: { id }, params: { expectedVersion } }),
}

export const messageApi = {
  page: (data: DirectoryQuery, signal: AbortSignal) =>
    apiRequest('post', '/i18n/messages/page', { data, signal }),
  get: (messageKey: string) => apiRequest('get', message, { path: { messageKey } }),
  create: (data: Input<'post', typeof messages>) => apiRequest('post', messages, { data }),
  update: (
    messageKey: string,
    expectedVersion: MessageUpdate['expectedVersion'],
    fields: Omit<MessageUpdate, 'expectedVersion'>,
  ) => apiRequest('put', message, { path: { messageKey }, data: { ...fields, expectedVersion } }),
  saveTranslation: (
    messageKey: string,
    localeCode: string,
    messageText: string,
    expectedVersion: string,
  ) =>
    apiRequest('put', translation, {
      path: { messageKey, localeCode },
      data: { messageText, expectedVersion },
    }),
  restoreTranslation: (messageKey: string, localeCode: string, expectedVersion: string) =>
    apiRequest('post', '/i18n/messages/{messageKey}/translations/{localeCode}/restore-standard', {
      path: { messageKey, localeCode },
      data: { expectedVersion },
    }),
  duplicates: (messageKey: string, localeCode: string, messageText: string) =>
    apiRequest('post', duplicates, { path: { messageKey, localeCode }, data: { messageText } }),
}
