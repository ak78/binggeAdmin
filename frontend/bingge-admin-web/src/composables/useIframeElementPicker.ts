import { ref, unref, type Ref } from 'vue'
import { ElMessage } from 'element-plus'
import { buildCssSelector, elementTextSample } from '@/utils/cssSelector'

export interface PickResult {
  selector: string
  textSample: string
}

/**
 * 在同源代理预览 iframe 内点选元素并生成 CSS 选择器。
 * 事件挂在 iframe 的 window 上，坐标使用 iframe 视口内的 clientX/Y。
 * <p>AI-GENERATED (Cursor)</p>
 */
export function useIframeElementPicker(
  iframeRef: Ref<HTMLIFrameElement | null>,
  canPick: () => boolean
) {
  const picking = ref(false)
  let hoveredEl: Element | null = null
  let styleEl: HTMLStyleElement | null = null
  let onPickedCb: ((result: PickResult) => void) | null = null
  let boundWin: Window | null = null
  let boundDoc: Document | null = null

  const HOVER_CLASS = 'bingge-pick-hover'
  const BANNER_ID = 'bingge-embed-banner'

  function getFrame(): { iframe: HTMLIFrameElement; doc: Document; win: Window } | null {
    const iframe = unref(iframeRef)
    const doc = iframe?.contentDocument
    const win = iframe?.contentWindow
    if (!iframe || !doc || !win) {
      return null
    }
    return { iframe, doc, win }
  }

  function isPickableTarget(el: Element | null): el is Element {
    if (!el || el === styleEl) return false
    if (el.id === BANNER_ID || el.closest(`#${BANNER_ID}`)) return false
    const tag = el.tagName
    if (tag === 'HTML' || tag === 'HEAD' || tag === 'BODY') return false
    return true
  }

  function clearHover(doc: Document) {
    doc.querySelectorAll(`.${HOVER_CLASS}`).forEach((n) => n.classList.remove(HOVER_CLASS))
    hoveredEl = null
  }

  function ensureStyle(doc: Document) {
    if (doc.getElementById('bingge-picker-style')) {
      return
    }
    styleEl = doc.createElement('style')
    styleEl.id = 'bingge-picker-style'
    styleEl.textContent = `
      .${HOVER_CLASS} {
        outline: 2px solid #409eff !important;
        outline-offset: 2px !important;
        cursor: crosshair !important;
        background-color: rgba(64, 158, 255, 0.08) !important;
      }
      html.bingge-picking, html.bingge-picking * { cursor: crosshair !important; }
      html.bingge-picking * { pointer-events: auto !important; }
    `
    doc.head?.appendChild(styleEl)
  }

  /** iframe 内部事件的坐标直接使用 clientX/Y；穿透 pointer-events:none 的节点 */
  function resolvePickTarget(e: MouseEvent, doc: Document): Element | null {
    const x = e.clientX
    const y = e.clientY
    if (typeof doc.elementsFromPoint === 'function') {
      for (const node of doc.elementsFromPoint(x, y)) {
        if (node instanceof Element && isPickableTarget(node)) {
          return node
        }
      }
    }
    let el = doc.elementFromPoint(x, y)
    if (!(el instanceof Element)) {
      el = e.target as Element
    }
    if (!isPickableTarget(el)) {
      return null
    }
    return el
  }

  function onMouseOver(e: MouseEvent) {
    if (!picking.value || !boundDoc) return
    const target = resolvePickTarget(e, boundDoc)
    if (!target || hoveredEl === target) return
    clearHover(boundDoc)
    hoveredEl = target
    target.classList.add(HOVER_CLASS)
  }

  function onPickClick(e: MouseEvent) {
    if (!picking.value || !boundDoc) return
    e.preventDefault()
    e.stopPropagation()
    const target = resolvePickTarget(e, boundDoc)
    if (!target) {
      ElMessage.warning('未命中可选元素，请点击页面中的文本或区块')
      return
    }
    const selector = buildCssSelector(target, boundDoc)
    const textSample = elementTextSample(target)
    const cb = onPickedCb
    stopPick()
    if (!cb) return
    cb({ selector, textSample })
    ElMessage.success(`已选取: ${selector}`)
  }

  function onKeyDown(e: KeyboardEvent) {
    if (!picking.value) return
    if (e.key === 'Escape') {
      stopPick()
      ElMessage.info('已取消点选')
    }
  }

  function attach(frame: { doc: Document; win: Window }) {
    boundDoc = frame.doc
    boundWin = frame.win
    ensureStyle(frame.doc)
    frame.doc.documentElement.classList.add('bingge-picking')
    frame.doc.addEventListener('mouseover', onMouseOver, true)
    frame.doc.addEventListener('click', onPickClick, true)
    frame.win.addEventListener('keydown', onKeyDown)
    window.addEventListener('keydown', onKeyDown)
  }

  function detach() {
    if (boundWin && boundDoc) {
      boundDoc.removeEventListener('mouseover', onMouseOver, true)
      boundDoc.removeEventListener('click', onPickClick, true)
      boundWin.removeEventListener('keydown', onKeyDown)
      boundDoc.documentElement.classList.remove('bingge-picking')
      clearHover(boundDoc)
    }
    window.removeEventListener('keydown', onKeyDown)
    boundWin = null
    boundDoc = null
  }

  function startPick(onPicked: (result: PickResult) => void): boolean {
    if (!canPick()) {
      ElMessage.warning('请使用「代理嵌入」加载预览后再点选（直链预览因跨域无法点选）')
      return false
    }
    const frame = getFrame()
    if (!frame?.doc.body) {
      ElMessage.warning('预览未就绪，请先点击「加载预览」并等待加载完成')
      return false
    }
    stopPick()
    picking.value = true
    onPickedCb = onPicked
    attach(frame)
    ElMessage.info('请在上方预览区域点击要抓取的元素，按 Esc 取消')
    return true
  }

  function stopPick() {
    const wasPicking = picking.value || onPickedCb
    picking.value = false
    onPickedCb = null
    if (wasPicking) {
      detach()
    }
  }

  /** iframe 加载完成后若处于点选模式则重新绑定事件 */
  function onIframeLoad() {
    if (!picking.value || !onPickedCb) return
    detach()
    const frame = getFrame()
    if (frame?.doc.body) {
      attach(frame)
    }
  }

  function getDocument(): Document | null {
    return getFrame()?.doc ?? null
  }

  return {
    picking,
    startPick,
    stopPick,
    onIframeLoad,
    getDocument
  }
}
