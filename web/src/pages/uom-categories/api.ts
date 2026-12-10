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
  save: (data: CategoryInput) => apiRequest('post', saveRoute, { data }),
  delete: ({ id, revision }: Category) =>
    apiRequest('delete', detailRoute, { path: { id }, params: { expectedRevision: revision } }),
}
