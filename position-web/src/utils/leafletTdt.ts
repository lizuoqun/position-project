import L from 'leaflet'

// 天地图矢量底图 + 注记（WGS84 / CGCS2000，与设备坐标一致，无需转换）
// 天地图 token 从环境变量 VITE_TIANDITU_TK 读取（配置在 .env）
const TDT_TOKEN = import.meta.env.VITE_TIANDITU_TK

if (!TDT_TOKEN) {
  console.warn('[leafletTdt] 未配置 VITE_TIANDITU_TK，请在 .env 中填写天地图密钥')
}

const buildTdtUrl = (layer: string) =>
  `https://t{s}.tianditu.gov.cn/${layer}_w/wmts?SERVICE=WMTS&REQUEST=GetTile&VERSION=1.0.0` +
  `&LAYER=${layer}&STYLE=default&TILEMATRIXSET=w&FORMAT=tiles` +
  `&TILEMATRIX={z}&TILEROW={y}&TILECOL={x}&tk=${TDT_TOKEN}`

const tdtVec = L.tileLayer(buildTdtUrl('vec'), {
  maxZoom: 18,
  subdomains: '01234567'
})

const tdtAnno = L.tileLayer(buildTdtUrl('cva'), {
  maxZoom: 18,
  subdomains: '01234567'
})

/** 创建天地图底图实例 */
export const createMap = (
  el: HTMLElement,
  center: [number, number] = [39.90923, 116.397428],
  zoom = 12
): L.Map => {
  const map = L.map(el, { center, zoom, zoomControl: true })
  tdtVec.addTo(map)
  tdtAnno.addTo(map)
  return map
}

export default { createMap }
