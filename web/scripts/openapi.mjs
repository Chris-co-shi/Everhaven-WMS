import { mkdir, readFile, writeFile } from 'node:fs/promises'
import { dirname } from 'node:path'
import process from 'node:process'
import { fileURLToPath, URL } from 'node:url'
import openapiTS, { astToString } from 'openapi-typescript'
import { checkWire } from './check-wire.mjs'

const file = (relative) => fileURLToPath(new URL(relative, import.meta.url))
const live = file('../../server/wms-bootstrap/target/openapi.json')
const snapshot = file('../openapi/wms.json')
const generated = file('../src/shared/api/generated/wms.d.ts')
const mode = process.argv[2]
if (!['generate', 'check', 'check-live'].includes(mode)) throw new Error('请选择生成或检查模式')

// generate 与 check-live 的输入均来自 WebContractTest 实际 HTTP 导出的文档。
const spec = JSON.parse(await readFile(mode === 'check' ? snapshot : live, 'utf8'))
const schemaText = JSON.stringify(spec, null, 2) + '\n'
const types = '// 此文件由 pnpm api:generate 生成。\n' + astToString(await openapiTS(spec))
for (const [path, expected] of [
  [snapshot, schemaText],
  [generated, types],
]) {
  if (mode === 'generate') {
    await mkdir(dirname(path), { recursive: true })
    await writeFile(path, expected)
  } else if ((await readFile(path, 'utf8')) !== expected) {
    throw new Error(`契约产物已变化，请运行 pnpm api:generate 并审查差异：${path}`)
  }
}

if (mode === 'check-live')
  await checkWire(spec, file('../../server/wms-bootstrap/target/contract-exchanges.json'))
