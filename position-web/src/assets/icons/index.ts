/**
 * 图标注册表：icons 目录下每个 svg 的懒加载器（键为文件名去扩展名）。
 *
 * 这里使用非 eager 的 glob，打包时每个 svg 会被拆成独立的小 chunk，
 * 只有真正渲染到的图标才会被请求；同时缓存已加载结果，重复使用不再发请求。
 */
const modules = import.meta.glob('./*.svg', {
  query: '?raw',
  import: 'default'
}) as Record<string, () => Promise<string>>

const loaders: Record<string, () => Promise<string>> = {}
for (const [path, loader] of Object.entries(modules)) {
  const file = path.split('/').pop() || ''
  loaders[file.replace(/\.svg$/, '')] = loader
}

const cache = new Map<string, string>()

/** 按名称加载 svg 原始文本，不存在时返回空串 */
export const loadIcon = async (name: string): Promise<string> => {
  const cached = cache.get(name)
  if (cached !== undefined) return cached
  const loader = loaders[name]
  if (!loader) return ''
  const svg = await loader()
  cache.set(name, svg)
  return svg
}
