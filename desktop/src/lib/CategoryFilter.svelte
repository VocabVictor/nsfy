<script lang="ts">
  import type { CategoryOption } from './message-format';

  let {
    options,
    value = $bindable(''),
  }: {
    options: CategoryOption[];
    value: string;
  } = $props();

  const segments = $derived(value ? value.split('/') : []);
  const parentPath = $derived(segments.slice(0, -1).join('/'));
  const parentLabel = $derived(segments.length > 1 ? segments.at(-2)! : '全部分类');
  const children = $derived(options.filter(option => {
    if (option.depth !== segments.length + 1) return false;
    if (!value) return true;
    return option.path.startsWith(`${value}/`);
  }));
</script>

<nav class="category-nav" aria-label="按分类筛选">
  {#if value}
    <button class="back" onclick={() => value = parentPath}>‹ {parentLabel}</button>
    <button class="active" aria-current="page">{segments.at(-1)}</button>
  {:else}
    <button class="active" aria-current="page">全部分类</button>
  {/if}
  {#each children as child}
    <button class="child" onclick={() => value = child.path}>{child.label}</button>
  {/each}
</nav>

<style>
  .category-nav {
    min-width: 0; display: flex; align-items: center; gap: 4px;
    overflow-x: auto; scrollbar-width: none;
    color: var(--text-3); font-size: 11px;
  }
  .category-nav::-webkit-scrollbar { display: none; }
  button {
    flex-shrink: 0; border: 1px solid transparent; border-radius: 6px;
    background: transparent; color: var(--text-3); padding: 3px 8px;
    font: inherit; cursor: pointer; transition: background-color 120ms ease, border-color 120ms ease, color 120ms ease; line-height: 1.3;
  }
  button:hover { background: var(--bg-3); color: var(--text-1); }
  button.active {
    border-color: var(--accent-border); background: var(--accent-dim);
    color: var(--accent-hover); font-weight: 600;
  }
  button.child, button.back {
    border-color: var(--border); background: var(--bg-1); color: var(--text-2);
  }
  button.child:hover, button.back:hover {
    border-color: var(--border-strong); background: var(--bg-2); color: var(--text-1);
  }
</style>
