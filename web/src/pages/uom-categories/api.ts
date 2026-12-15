import { apiRequest, type Input, type Payload } from '@/shared/api'

const pageRoute = '/uom-category/page'
const saveRoute = '/uom-category/save'
const detailRoute = '/uom-category/{id}'
export type Category = Payload<'get', typeof detailRoute>
export type CategoryQuery = Input<'post', typeof pageRoute>
export type SortField = NonNullable<NonNullable<CategoryQuery['params']>['sortBy']>
export type CategoryInput = Input<'post', typeof saveRoute>

export const categories = {
  page: (data: CategoryQuery, signal: AbortSignal) =>
    apiRequest('post', pageRoute, { data, signal }),
  get: (id: string, signal: AbortSignal) =>
    apiRequest('get', detailRoute, { path: { id }, signal }),
  save: (data: CategoryInput, requestId: string) =>
    apiRequest('post', saveRoute, { data, headers: { 'Idempotency-Key': requestId } }),
}

const unitPage = '/masterdata/units/page'
const unitDetail = '/masterdata/units/{id}'
const unitSave = '/masterdata/units/save'
const unitConversion = '/masterdata/units/preview-conversion'
const unitQuantity = '/masterdata/units/preview-quantity'
export type Unit = Payload<'get', typeof unitDetail>
export type UnitQuery = Input<'post', typeof unitPage>
export type UnitInput = Input<'post', typeof unitSave>
export type Conversion = Payload<'post', typeof unitConversion>

export const units = {
  page: (data: UnitQuery, signal: AbortSignal) => apiRequest('post', unitPage, { data, signal }),
  get: (id: string, signal: AbortSignal) => apiRequest('get', unitDetail, { path: { id }, signal }),
  save: (data: UnitInput, requestId: string) =>
    apiRequest('post', unitSave, { data, headers: { 'Idempotency-Key': requestId } }),
  convert: (data: Input<'post', typeof unitConversion>, signal: AbortSignal) =>
    apiRequest('post', unitConversion, { data, signal }),
  checkQuantity: (data: Input<'post', typeof unitQuantity>, signal: AbortSignal) =>
    apiRequest('post', unitQuantity, { data, signal }),
}

const categoryAction = '/uom-category/{id}/actions/{action}'
const unitAction = '/masterdata/units/{id}/actions/{action}'
const categoryHistory = '/uom-category/{id}/history/page'
const unitHistory = '/masterdata/units/{id}/history/page'
export type ObjectKind = 'category' | 'unit'
export type LifecycleAction = 'enable' | 'disable' | 'void' | 'delete'
export type HistoryEntry = Payload<'post', typeof unitHistory>['records'][number]

export const catalogOperations = {
  dependencies: (kind: ObjectKind, id: string, action: LifecycleAction, signal: AbortSignal) =>
    kind === 'category'
      ? apiRequest('get', '/uom-category/{id}/dependencies', {
          path: { id },
          params: { action },
          signal,
        })
      : apiRequest('get', '/masterdata/units/{id}/dependencies', {
          path: { id },
          params: { action },
          signal,
        }),
  act: (
    kind: ObjectKind,
    id: string,
    action: LifecycleAction,
    data: Input<'post', typeof unitAction>,
  ) =>
    kind === 'category'
      ? apiRequest('post', categoryAction, { path: { id, action }, data })
      : apiRequest('post', unitAction, { path: { id, action }, data }),
  history: (kind: ObjectKind, id: string, pageNo: number, signal: AbortSignal) => {
    const data = { pageNo, pageSize: 15, params: {} }
    return kind === 'category'
      ? apiRequest('post', categoryHistory, { path: { id }, data, signal })
      : apiRequest('post', unitHistory, { path: { id }, data, signal })
  },
  receipt: (
    kind: ObjectKind,
    requestId: string,
    operation: LifecycleAction | 'save',
    signal: AbortSignal,
  ) =>
    kind === 'category'
      ? apiRequest('get', '/uom-category/commands/{requestId}', {
          path: { requestId },
          params: { operation },
          signal,
        })
      : apiRequest('get', '/masterdata/units/commands/{requestId}', {
          path: { requestId },
          params: { operation },
          signal,
        }),
}
