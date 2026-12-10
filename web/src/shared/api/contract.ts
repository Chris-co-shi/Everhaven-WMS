import type { components, paths } from './generated/wms'

export type Schema = components['schemas']
type Method = 'get' | 'post' | 'put' | 'patch' | 'delete'
export type Route<M extends Method> = {
  [P in keyof paths]: NonNullable<paths[P][M]> extends never ? never : P
}[keyof paths]
type Op<M extends Method, P extends Route<M>> = NonNullable<paths[P][M]>
type JsonContent<R> = R extends { content: { 'application/json': infer B } } ? B : never
type SuccessData<R> = R extends { code: 'success'; data: infer D } ? D : never
export type Payload<M extends Method, P extends Route<M>> =
  Op<M, P> extends { responses: infer R }
    ? SuccessData<JsonContent<R[keyof R & (200 | 201)]>>
    : never
export type Input<M extends Method, P extends Route<M>> =
  Op<M, P> extends { requestBody: infer R } ? JsonContent<R> : never

type Arguments<M extends Method, P extends Route<M>> =
  Op<M, P> extends { parameters: infer A } ? A : never
export type Options<M extends Method, P extends Route<M>> = (Arguments<M, P> extends {
  path: infer A
}
  ? { path: A }
  : { path?: never }) &
  (Arguments<M, P> extends { query?: infer A } ? { params?: A } : { params?: never }) &
  ([Input<M, P>] extends [never] ? { data?: never } : { data: Input<M, P> }) & {
    signal?: AbortSignal
    headers?: Record<string, string>
    onETag?: (value: string) => void
    onNotModified?: (() => Payload<M, P>) & (M extends 'get' ? unknown : never)
  }
