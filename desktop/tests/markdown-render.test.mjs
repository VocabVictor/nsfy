import assert from 'node:assert/strict';
import test, { after } from 'node:test';
import createDOMPurify from 'dompurify';
import { JSDOM } from 'jsdom';
import { renderMarkdown } from '../src/lib/markdown-render.ts';

const window = new JSDOM('').window;
const sanitizer = createDOMPurify(window);
after(() => window.close());

test('renders common Markdown structures', () => {
  const html = renderMarkdown('# 标题\n\n**加粗**、`代码`\n\n- 第一项\n- 第二项', sanitizer);
  assert.match(html, /<h1>标题<\/h1>/);
  assert.match(html, /<strong>加粗<\/strong>/);
  assert.match(html, /<code>代码<\/code>/);
  assert.match(html, /<ul>/);
});

test('removes executable HTML, dangerous links, styles, and remote images', () => {
  const html = renderMarkdown(
    '<script>alert(1)</script><b onclick="alert(2)" style="color:red">安全文本</b>\n\n' +
    '[危险](javascript:alert(3)) ![追踪](https://tracker.invalid/pixel.png)',
    sanitizer,
  );
  assert.doesNotMatch(html, /script|onclick|style=|href=|src=|javascript:|<img/i);
  assert.match(html, /安全文本/);
});
