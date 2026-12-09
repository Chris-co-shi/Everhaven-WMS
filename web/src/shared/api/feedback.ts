import { translate } from '@/shared/i18n'
import { ApiError } from './client'

function isStale(error: ApiError) {
  return [
    'framework.i18n.stale_version',
    'LOCALE_STALE',
    'DATA_VERSION_CONFLICT',
    'UOM_CATEGORY_STALE',
  ].includes(error.code)
}

export function requestFeedback(error: unknown, writing = false): string {
  if (!(error instanceof ApiError))
    return translate(writing ? 'common.unknownWrite' : 'common.requestFailed')
  if (writing && error.writeOutcomeUnknown) return translate('common.unknownWrite')
  if (isStale(error)) return translate('common.versionConflict')
  if (error.message) return error.message
  if (error.status === 401) return translate('common.authentication')
  if (error.status === 403) return translate('common.forbidden')
  if (error.status === 404) return translate('common.notFound')
  return translate('common.requestFailed')
}

export function needsReload(error: unknown) {
  return !(error instanceof ApiError) || isStale(error) || error.writeOutcomeUnknown
}
