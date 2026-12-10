type DiagnosticKind =
  | 'vue-error'
  | 'window-error'
  | 'unhandled-rejection'
  | 'chunk-load-error'
  | 'api-timeout'
  | 'api-network'
  | 'api-offline'
  | 'api-server-error'
  | 'invalid-api-response'

const revision: unknown = import.meta.env.VITE_WMS_BUILD_VERSION

// 本地诊断只接收固定分类和有效的后端相关标识。
export function reportDiagnostic(kind: DiagnosticKind, requestId?: unknown) {
  const validId =
    typeof requestId === 'string' &&
    /^[a-f0-9]{8}(?:-[a-f0-9]{4}){3}-[a-f0-9]{12}$/i.test(requestId)
  console.warn('[EverHaven WMS]', {
    kind,
    version:
      typeof revision === 'string' && /^[a-f0-9]{7,64}(?:-stage7)?$/.test(revision)
        ? revision
        : 'local',
    online: navigator.onLine,
    ...(validId ? { requestId } : {}),
  })
}
