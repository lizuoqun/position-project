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

// leaflet-trackplayer 未提供类型声明，运行时通过 L.TrackPlayer 挂载（见 utils/trackPlayer.ts）
declare module 'leaflet-trackplayer'

declare module '*.vue' {
  import type { DefineComponent } from 'vue'
  const component: DefineComponent<object, object, unknown>
  export default component
}
