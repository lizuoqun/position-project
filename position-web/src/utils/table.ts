/** 分页表格的连续序号：跨页递增，而非每页从 1 开始 */
export const rowIndex = (pageNum: number, pageSize: number) => (index: number) =>
  (pageNum - 1) * pageSize + index + 1
