import js from '@eslint/js'
import pluginVue from 'eslint-plugin-vue'
import { withVueTs, vueTsConfigs } from '@vue/eslint-config-typescript'
import eslintConfigPrettier from 'eslint-config-prettier/flat'

// Steiger 使用 TypeScript 的模块解析，无法识别指向 .vue 文件的导入。
const internalImport = String.raw`^@\x2f(?:pages\x2f[^\x2f]+\x2f|shared\x2f.*\.vue$)`

export default withVueTs(
  {
    name: 'everhaven-wms-web/ignores',
    ignores: [
      '**/dist/**',
      'src/shared/api/generated/**',
      '**/dist-ssr/**',
      '**/coverage/**',
      '**/test-results/**',
      '**/playwright-report/**',
    ],
  },

  js.configs.recommended,

  pluginVue.configs['flat/essential'],

  vueTsConfigs.recommended,

  {
    name: 'everhaven-wms-web/custom-rules',

    files: ['**/*.{ts,mts,tsx,vue}'],

    rules: {
      'no-console': 'off',
      'no-debugger': 'error',

      'no-restricted-syntax': [
        'error',
        {
          selector: `:matches(ImportDeclaration, ImportExpression, ExportNamedDeclaration, ExportAllDeclaration)[source.value=/${internalImport}/]`,
          message: '请通过对应 Slice 或 Shared Segment 的 Public API 导入。',
        },
      ],

      '@typescript-eslint/no-explicit-any': 'warn',

      '@typescript-eslint/no-unused-vars': [
        'error',
        {
          argsIgnorePattern: '^_',
          caughtErrorsIgnorePattern: '^_',
        },
      ],
    },
  },

  eslintConfigPrettier,
)
