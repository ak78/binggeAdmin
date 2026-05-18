/**
 * 根据 DOM 节点生成尽量简短且唯一的 CSS 选择器（用于点选拾取）。
 */

function escapeCssIdent(value: string): string {
  if (typeof CSS !== 'undefined' && CSS.escape) {
    return CSS.escape(value)
  }
  return value.replace(/([ !"#$%&'()*+,./:;<=>?@[\\\]^`{|}~])/g, '\\$1')
}

function isUnique(selector: string, root: ParentNode, el: Element): boolean {
  try {
    const nodes = root.querySelectorAll(selector)
    return nodes.length === 1 && nodes[0] === el
  } catch {
    return false
  }
}

/** 为元素生成 CSS 选择器 */
export function buildCssSelector(el: Element, root: ParentNode = document): string {
  if (!(el instanceof Element)) {
    return ''
  }

  if (el.id) {
    const byId = `#${escapeCssIdent(el.id)}`
    if (isUnique(byId, root, el)) {
      return byId
    }
  }

  const classList = Array.from(el.classList).filter(
    (c) => c && !c.startsWith('bingge-') && !/^el-/.test(c)
  )
  if (classList.length) {
    const tag = el.tagName.toLowerCase()
    const byClass = `${tag}.${classList.map(escapeCssIdent).join('.')}`
    if (isUnique(byClass, root, el)) {
      return byClass
    }
    const byFirstClass = `${tag}.${escapeCssIdent(classList[0])}`
    if (isUnique(byFirstClass, root, el)) {
      return byFirstClass
    }
  }

  const parts: string[] = []
  let current: Element | null = el
  while (current && current !== root && current.nodeType === 1) {
    let part = current.tagName.toLowerCase()
    if (current.id) {
      part = `#${escapeCssIdent(current.id)}`
      parts.unshift(part)
      break
    }
    const parent = current.parentElement
    if (parent) {
      const siblings = Array.from(parent.children).filter((c) => c.tagName === current!.tagName)
      if (siblings.length > 1) {
        const index = siblings.indexOf(current) + 1
        part += `:nth-of-type(${index})`
      }
    }
    parts.unshift(part)
    current = current.parentElement
    if (parts.length > 6) {
      break
    }
  }

  const path = parts.join(' > ')
  if (isUnique(path, root, el)) {
    return path
  }
  return path || el.tagName.toLowerCase()
}

/** 元素可见文本摘要 */
export function elementTextSample(el: Element, maxLen = 80): string {
  const text = (el.textContent ?? '').replace(/\s+/g, ' ').trim()
  if (!text) {
    if (el instanceof HTMLImageElement && el.alt) {
      return el.alt
    }
    if (el instanceof HTMLAnchorElement && el.getAttribute('href')) {
      return el.getAttribute('href') ?? ''
    }
  }
  return text.length > maxLen ? `${text.slice(0, maxLen)}…` : text
}
