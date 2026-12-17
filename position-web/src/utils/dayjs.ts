import dayjs from 'dayjs'
import 'dayjs/locale/zh-cn'
import relativeTime from 'dayjs/plugin/relativeTime'
import localizedFormat from 'dayjs/plugin/localizedFormat'
import duration from 'dayjs/plugin/duration'
import utc from 'dayjs/plugin/utc'

// 统一启用插件与中文语言，全项目从 '@/utils/dayjs' 引入即可
dayjs.extend(relativeTime)
dayjs.extend(localizedFormat)
dayjs.extend(duration)
dayjs.extend(utc)
dayjs.locale('zh-cn')

export default dayjs
