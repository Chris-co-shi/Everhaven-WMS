import { readFile } from 'node:fs/promises'
import process from 'node:process'
import Ajv2020 from 'ajv/dist/2020.js'
import addFormats from 'ajv-formats'

/** 对照同次服务端导出的 OpenAPI 3.1 校验真实 HTTP 样本，认证凭据不落盘。 */
export async function checkWire(spec, evidencePath) {
  const exchanges = JSON.parse(await readFile(evidencePath, 'utf8'))
  if (!exchanges.length) throw new Error('缺少 HTTP 样本')
  const ajv = new Ajv2020({ strict: false })
  addFormats(ajv)
  const paths = Object.keys(spec.paths).sort((a, b) => a.includes('{') - b.includes('{'))
  for (const exchange of exchanges) {
    const parts = exchange.path.split('/')
    const path = paths.find((candidate) => {
      const pattern = candidate.split('/')
      return (
        parts.length === pattern.length &&
        pattern.every((p, i) => p.startsWith('{') || p === parts[i])
      )
    })
    const operation = spec.paths[path]?.[exchange.method.toLowerCase()]
    const response = operation?.responses[exchange.status]
    if (!response)
      throw new Error(`缺少操作或响应定义 ${exchange.method} ${exchange.path} ${exchange.status}`)
    const validate = (schema, value) => {
      const check = ajv.compile({ ...schema, components: spec.components })
      if (!check(value))
        throw new Error(
          `${exchange.method} ${path} ${exchange.status}: ${ajv.errorsText(check.errors)}`,
        )
    }
    if (exchange.request !== null && exchange.status < 400)
      validate(operation.requestBody.content['application/json'].schema, exchange.request)
    if (response.content) validate(response.content['application/json'].schema, exchange.response)
    else if (exchange.response !== null) throw new Error(`${path} 意外返回响应体`)
  }
  process.stdout.write(`已校验 ${exchanges.length} 组实际 HTTP 请求与响应。\n`)
}
