<script lang="ts">
  let { segments }: { segments: string[] } = $props();
</script>

{#if segments.length}
  <div class="category-path" aria-label={`分类：${segments.join('，')}`}>
    {#each segments as segment, index}
      {#if index > 0}<span class="separator">/</span>{/if}
      <span class="segment">{segment}</span>
    {/each}
  </div>
{/if}

<style>
  .category-path {
    display: inline-flex; align-items: center; gap: 3px;
    min-width: 0; overflow-x: auto; scrollbar-width: none;
    padding: 1px 6px; border-radius: 5px;
    background: var(--bg-2); border: 1px solid var(--border-subtle);
  }
  .category-path::-webkit-scrollbar { display: none; }
  .segment {
    flex-shrink: 0; color: var(--text-2); font-size: 10.5px; font-weight: 500;
  }
  .separator {
    flex-shrink: 0; color: var(--text-4); font-family: var(--font-mono); font-size: 10px;
  }
</style>
