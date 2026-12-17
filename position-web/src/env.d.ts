/// <reference types="vite/client" />

interface ImportMetaEnv {
  /** 天地图密钥（.env 中配置） */
  readonly VITE_TIANDITU_TK: string
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}

// 由 unplugin-auto-import 生成（首次启动 dev/build 后自动产生）
/// <reference path="./auto-imports.d.ts" />

declare module '*.vue' {
  import type { DefineComponent } from 'vue'
  const component: DefineComponent<object, object, unknown>
  export default component
}
