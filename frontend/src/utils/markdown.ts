import MarkdownIt from 'markdown-it'
import DOMPurify from 'dompurify'

const md = new MarkdownIt({ html: false, linkify: true, breaks: true })

/**
 * Markdown 渲染 + XSS 过滤。
 * 模型输出属于不可信内容（可能被提示词注入诱导输出恶意 HTML），v-html 前必须消毒。
 */
export function renderMarkdown(src: string): string {
  return DOMPurify.sanitize(md.render(src))
}
