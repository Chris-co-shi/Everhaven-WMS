import js from '@eslint/js'
import pluginVue from 'eslint-plugin-vue'
import { withVueTs, vueTsConfigs } from '@vue/eslint-config-typescript'
import eslintConfigPrettier from 'eslint-config-prettier/flat'

export default withVueTs(
  {
    name: 'everhaven-wms-web/ignores',
    ignores: [
      '**/dist/**',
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
