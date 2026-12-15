import { onMounted, onUnmounted, ref, watch, type Ref } from 'vue'

/**
 * 让表格行高自动填满容器：根据可用高度 / 行数算出每行高度。
 * 行高有下限（minRowHeight），行数过多时不再压缩，表格区域自然滚动。
 *
 * 用法：
 *   const wrapRef = ref<HTMLElement | null>(null)
 *   const { rowHeight } = useRowFill(listRef, wrapRef)
 *   模板：<div ref="wrapRef"><el-table :row-style="{ height: rowHeight + 'px' }" ...></div>
 */
export function useRowFill(
  listRef: Ref<any[]>,
  wrapRef: Ref<HTMLElement | null>,
  minRowHeight = 46
) {
  const rowHeight = ref<number>(minRowHeight)
  const headerHeight = 40 // el-table 表头大致高度

  const measure = () => {
    const wrap = wrapRef.value
    if (!wrap) return
    const rows = listRef.value.length
    const pager = wrap.querySelector<HTMLElement>('.pager')
    const pagerHeight = pager?.offsetHeight ?? 0
    const cs = window.getComputedStyle(wrap)
    const paddingV = parseFloat(cs.paddingTop) + parseFloat(cs.paddingBottom)
    const available = wrap.clientHeight - headerHeight - pagerHeight - paddingV - 4
    const h = rows > 0 ? Math.floor(available / rows) : minRowHeight
    rowHeight.value = Math.max(minRowHeight, h)
  }

  let ro: ResizeObserver | undefined

  onMounted(() => {
    requestAnimationFrame(measure)
    if (wrapRef.value && typeof ResizeObserver !== 'undefined') {
      ro = new ResizeObserver(() => measure())
      ro.observe(wrapRef.value)
    }
    window.addEventListener('resize', measure)
  })

  onUnmounted(() => {
    ro?.disconnect()
    window.removeEventListener('resize', measure)
  })

  watch(listRef, () => requestAnimationFrame(measure))

  return { rowHeight, measure }
}
