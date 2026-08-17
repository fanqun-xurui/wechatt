import js from '@eslint/js'
import pluginVue from 'eslint-plugin-vue'

export default [
  {
    name: 'app/files-to-lint',
    files: ['**/*.{js,mjs,jsx,vue}'],
  },

  {
    name: 'app/files-to-ignore',
    ignores: [
      '**/dist/**',
      '**/dist-ssr/**',
      '**/coverage/**',
      // 未挂载路由的历史脚手架/实验页，保留作可能的二次开发参考。
      '**/src/views/BaseInfoManage/**',
      '**/src/views/Dashboard/test.vue',
    ],
  },

  js.configs.recommended,
  ...pluginVue.configs['flat/essential'],
  {
    rules: {
      // 项目大量采用 index.vue/业务名.vue，文件名由路由和目录提供上下文。
      'vue/multi-word-component-names': 'off',
      // 未读取异常对象不影响错误处理逻辑。
      'no-unused-vars': ['error', { argsIgnorePattern: '^_', caughtErrors: 'none' }],
    },
  },
]
