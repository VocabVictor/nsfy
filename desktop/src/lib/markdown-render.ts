import createDOMPurify from 'dompurify';
import { marked } from 'marked';

export interface MarkdownSanitizer {
  sanitize(source: string, options?: Record<string, unknown>): string | unknown;
}

const browserSanitizer = typeof window === 'undefined' ? null : createDOMPurify(window);

export function renderMarkdown(source: string, sanitizer: MarkdownSanitizer | null = browserSanitizer): string {
  if (!sanitizer) throw new Error('Markdown sanitizer is unavailable');
  const parsed = marked.parse(source, { async: false, breaks: true, gfm: true });
  return String(sanitizer.sanitize(String(parsed), {
    ALLOW_UNKNOWN_PROTOCOLS: false,
    FORBID_TAGS: ['audio', 'embed', 'form', 'iframe', 'img', 'object', 'style', 'video'],
    FORBID_ATTR: ['href', 'src', 'style'],
  }));
}
