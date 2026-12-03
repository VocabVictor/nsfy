<script lang="ts">
  import { servers, topics } from './stores/nsfy';

  let {
    serverUrl = $bindable(),
    topicName = $bindable(),
  }: {
    serverUrl: string;
    topicName: string;
  } = $props();

  let pickerOpen = $state(false);

  const currentServerName = $derived(
    $servers.find(s => s.url === serverUrl)?.name || serverUrl || '未配置服务器',
  );
  const serverTopics = $derived($topics.filter(t => t.server === serverUrl));
</script>

<svelte:window onclick={() => { if (pickerOpen) pickerOpen = false; }} />

<div class="field">
  <span class="field-lbl">目标节点与频道</span>
  <div class="target-box">
    <button
      type="button"
      class="target-trigger"
      onclick={(e) => { e.stopPropagation(); pickerOpen = !pickerOpen; }}
    >
      <span class="target-text">
        {currentServerName} / <b>{topicName || 'default'}</b>
      </span>
      <span class="chev">▾</span>
    </button>

    {#if pickerOpen}
      <!-- svelte-ignore a11y_no_static_element_interactions -->
      <div
        class="target-pop"
        onclick={(e) => e.stopPropagation()}
        onkeydown={(e) => { if (e.key === 'Escape') pickerOpen = false; }}
      >
        <div class="pop-sec-lbl">选择服务器节点</div>
        <div class="pop-chips">
          {#each $servers as s}
            <button
              type="button"
              class="p-chip"
              class:on={serverUrl === s.url}
              onclick={() => serverUrl = s.url}
            >{s.name}</button>
          {/each}
        </div>

        <div class="pop-sec-lbl">切换或输入频道名</div>
        {#if serverTopics.length > 0}
          <div class="pop-chips">
            {#each serverTopics as t}
              <button
                type="button"
                class="p-chip"
                class:on={topicName === t.name}
                onclick={() => { topicName = t.name; pickerOpen = false; }}
              ># {t.name}</button>
            {/each}
          </div>
        {/if}
        <input
          aria-label="自定义频道名"
          type="text"
          class="pop-input"
          placeholder="输入任意频道名，如 alerts…"
          bind:value={topicName}
        />
      </div>
    {/if}
  </div>
</div>

<style>
  .field { display: flex; flex-direction: column; gap: 5px; }
  .field-lbl { font-size: 11.5px; font-weight: 500; color: var(--ink-3); }
  .target-box { position: relative; }
  .target-trigger {
    width: 100%; height: 34px; padding: 0 11px; border-radius: var(--r-sm); border: none;
    background: var(--bg-inset); color: var(--ink-1); font-size: 12.5px;
    display: flex; align-items: center; justify-content: space-between; cursor: pointer;
  }
  .target-trigger:hover { background: #e6ecf4; }
  .target-text { white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
  .chev { color: var(--ink-3); font-size: 12px; }
  .target-pop {
    position: absolute; left: 0; right: 0; top: calc(100% + 6px); z-index: 40;
    padding: 10px; border-radius: var(--r-md); background: var(--bg-sheet);
    box-shadow: 0 12px 32px rgba(15, 23, 42, 0.15), 0 0 0 1px var(--line-strong);
    display: flex; flex-direction: column; gap: 7px;
  }
  .pop-sec-lbl { font-size: 11px; font-weight: 600; color: var(--ink-3); }
  .pop-chips { display: flex; flex-wrap: wrap; gap: 5px; }
  .p-chip {
    padding: 3px 9px; border-radius: 6px; border: none;
    background: var(--bg-inset); color: var(--ink-2); font-size: 11.5px; cursor: pointer;
  }
  .p-chip.on { background: var(--accent); color: #fff; font-weight: 600; }
  .pop-input {
    height: 30px; padding: 0 9px; border-radius: 6px;
    border: 1px solid var(--line-strong); background: #fff; font-size: 12px;
  }
</style>
