<script lang="ts">
  import { servers } from './stores/nsfy';

  let {
    onAdd,
    onClose,
  }: {
    onAdd: (server: string, name: string) => void;
    onClose: () => void;
  } = $props();

  let serverUrl = $state('');
  let topicName = $state('');

  $effect(() => {
    if (!serverUrl && $servers[0]) serverUrl = $servers[0].url;
  });

  function focusOnMount(el: HTMLElement) { el.focus(); }

  function submit() {
    const trimmed = topicName.trim();
    if (!trimmed || !serverUrl) return;
    onAdd(serverUrl, trimmed);
    onClose();
  }
</script>

<!-- svelte-ignore a11y_no_static_element_interactions -->
<div class="sub-popover" onkeydown={(e) => {
  if (e.key === 'Escape') onClose();
  if (e.key === 'Enter') submit();
}}>
  <div class="srv-pills" role="radiogroup" aria-label="选择服务器节点">
    {#each $servers as s}
      <button
        type="button"
        role="radio"
        aria-checked={serverUrl === s.url}
        class="srv-chip"
        class:on={serverUrl === s.url}
        onclick={() => serverUrl = s.url}
      >{s.name}</button>
    {/each}
  </div>
  <input
    aria-label="新频道名称"
    type="text"
    autocomplete="off"
    spellcheck="false"
    placeholder="输入频道名，如 alerts…"
    bind:value={topicName}
    use:focusOnMount
  />
  <div class="sub-actions">
    <button type="button" class="btn-soft" onclick={onClose}>取消</button>
    <button type="button" class="btn-primary" style="height:28px;padding:0 11px" disabled={!topicName.trim()} onclick={submit}>订阅</button>
  </div>
</div>

<style>
  .sub-popover {
    padding: 10px; border-radius: var(--r-md); background: var(--bg-subtle);
    box-shadow: 0 0 0 1px var(--line-strong);
    display: flex; flex-direction: column; gap: 7px;
  }
  .srv-pills { display: flex; gap: 4px; flex-wrap: wrap; }
  .srv-chip {
    padding: 2px 8px; border-radius: 5px; border: none;
    background: #e2e8f0; color: var(--ink-2); font-size: 11px; cursor: pointer;
  }
  .srv-chip.on { background: var(--accent); color: #fff; font-weight: 600; }
  .sub-popover input {
    height: 30px; padding: 0 9px; border-radius: 6px; border: 1px solid var(--line-strong);
    background: #fff; font-size: 12.5px;
  }
  .sub-actions { display: flex; justify-content: flex-end; gap: 6px; }
</style>
