<script lang="ts">
  import { renderMarkdown } from './markdown-render';

  let { source }: { source: string } = $props();
  const html = $derived(renderMarkdown(source));
</script>

<div class="markdown">{@html html}</div>

<style>
  .markdown { color: var(--ink-2); font-size: 13px; line-height: 1.58; word-break: break-word; }
  .markdown :global(p) { margin: 0 0 7px; text-wrap: pretty; }
  .markdown :global(p:last-child) { margin-bottom: 0; }
  .markdown :global(h1), .markdown :global(h2), .markdown :global(h3),
  .markdown :global(h4), .markdown :global(h5), .markdown :global(h6) {
    margin: 12px 0 5px; color: var(--ink-1); line-height: 1.35; font-weight: 600; text-wrap: balance;
  }
  .markdown :global(h1) { font-size: 16px; }
  .markdown :global(h2) { font-size: 14.5px; }
  .markdown :global(h3) { font-size: 13.5px; }
  .markdown :global(ul), .markdown :global(ol) { margin: 5px 0; padding-left: 19px; }
  .markdown :global(li) { margin: 2px 0; }
  .markdown :global(blockquote) {
    margin: 8px 0;
    padding: 3px 0 3px 12px;
    border-left: 2.5px solid var(--accent-border);
    color: var(--ink-3);
  }
  .markdown :global(code) {
    padding: 1.5px 5.5px; border-radius: 5px; background: var(--bg-subtle);
    color: var(--ink-1); font-family: var(--font-mono); font-size: 0.9em;
  }
  .markdown :global(pre) {
    margin: 7px 0; padding: 9px 12px; overflow-x: auto;
    border: 1px solid rgba(15, 23, 42, 0.065); border-radius: var(--r-sm); background: #f4f6fa;
  }
  .markdown :global(pre code) {
    padding: 0; background: transparent; color: #1e293b;
    white-space: pre; font-size: 12px; line-height: 1.52;
  }
  .markdown :global(a) { color: var(--accent); text-decoration: underline; text-underline-offset: 2px; cursor: not-allowed; }
  .markdown :global(del) { color: var(--ink-4); }
  .markdown :global(hr) { margin: 10px 0; border: 0; border-top: 1px solid var(--line); }
  .markdown :global(table) { width: 100%; margin: 8px 0; border-collapse: collapse; font-size: 12px; }
  .markdown :global(th), .markdown :global(td) {
    padding: 6px 9px; border: 1px solid var(--line); text-align: left;
  }
  .markdown :global(th) { background: #f8fafc; color: var(--ink-1); font-weight: 600; }
</style>
