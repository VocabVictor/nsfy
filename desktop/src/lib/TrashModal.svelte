<script lang="ts">
  import {
    discardTrash, emptyTrash, restoreTrashMessages, trash, trashRef, topicTheme, type TrashMessage,
  } from './stores/nsfy';

  let { onclose }: { onclose: () => void } = $props();

  function restore(message: TrashMessage) {
    restoreTrashMessages([trashRef(message)]);
  }
  function restoreAll() {
    restoreTrashMessages($trash.map(trashRef));
  }
  function discard(message: TrashMessage) {
    if (confirm('永久删除这条消息？删除后无法恢复。')) discardTrash([trashRef(message)]);
  }
  function discardAll() {
    if (confirm('永久清空回收站？删除后无法恢复。')) emptyTrash();
  }
</script>

<!-- svelte-ignore a11y_no_static_element_interactions -->
<div
  class="overlay"
  onclick={(e) => { if (e.target === e.currentTarget) onclose(); }}
  onkeydown={(e) => { if (e.key === 'Escape') onclose(); }}
>
  <dialog open class="trash-panel" aria-label="回收站">
    <header>
      <div>
        <h2>回收站</h2>
        <p>本地已回收消息，服务器历史数据不受影响</p>
      </div>
      <button type="button" class="close" aria-label="关闭" onclick={onclose}>×</button>
    </header>

    <div class="trash-bar">
      <span>共 {$trash.length} 条记录</span>
      <div class="spacer"></div>
      <button type="button" class="btn-soft" disabled={!$trash.length} onclick={restoreAll}>全部恢复</button>
      <button type="button" class="btn-soft danger" disabled={!$trash.length} onclick={discardAll}>永久清空</button>
    </div>

    <div class="trash-list">
      {#each [...$trash].reverse() as message (`${message.server}/${message.topicName}/${message.id}`)}
        {@const theme = topicTheme(message.topicName)}
        <article>
          <div class="meta">
            <span class="src-pill" style="background:{theme.bg};color:{theme.fg}"># {message.topicName}</span>
            <span>{new Date(message.deletedAt).toLocaleString('zh-CN')}</span>
          </div>
          {#if message.title}<h3>{message.title}</h3>{/if}
          <p class="body">{message.message}</p>
          <div class="item-actions">
            <button type="button" class="btn-soft" onclick={() => restore(message)}>恢复</button>
            <button type="button" class="btn-soft danger" onclick={() => discard(message)}>永久删除</button>
          </div>
        </article>
      {:else}
        <div class="empty">回收站为空</div>
      {/each}
    </div>
  </dialog>
</div>

<style>
  .overlay {
    position: fixed; inset: 0; z-index: 70;
    background: rgba(15, 23, 42, 0.24);
    display: grid; place-items: center;
  }
  .trash-panel {
    width: 560px; max-width: calc(100vw - 36px); height: min(580px, calc(100vh - 36px));
    display: flex; flex-direction: column; background: var(--bg-sheet);
    border-radius: var(--r-lg); border: none;
    box-shadow: var(--shadow-modal); position: relative; margin: 0; padding: 0; color: inherit;
    overflow: hidden;
  }
  header {
    display: flex; align-items: flex-start; padding: 15px 18px 12px;
    border-bottom: 1px solid var(--line); background: var(--bg-sheet);
  }
  h2 { font-size: 15px; font-weight: 600; color: var(--ink-1); }
  header p { margin-top: 2px; color: var(--ink-3); font-size: 12px; }
  .close {
    margin-left: auto; width: 28px; height: 28px; border: none; border-radius: 6px;
    background: var(--bg-inset); color: var(--ink-2); font-size: 17px; cursor: pointer;
    display: grid; place-items: center;
  }
  .trash-bar {
    display: flex; align-items: center; gap: 6px; padding: 8px 18px;
    color: var(--ink-3); font-size: 12px; background: #f8fafc; border-bottom: 1px solid var(--line);
  }
  .spacer { flex: 1; }
  .danger { color: var(--danger-ink); }
  .trash-list {
    flex: 1; overflow-y: auto; overscroll-behavior: contain; padding: 12px 18px 16px;
    background: var(--bg-mist); display: flex; flex-direction: column; gap: 8px;
  }
  article {
    padding: 11px 13px; border-radius: var(--r-md);
    background: var(--bg-sheet); box-shadow: var(--shadow-card);
  }
  .meta { display: flex; align-items: center; justify-content: space-between; color: var(--ink-3); font-size: 11.5px; }
  .src-pill { padding: 2px 8px; border-radius: 5px; font-size: 11px; font-weight: 600; }
  h3 { margin-top: 6px; font-size: 13.5px; font-weight: 600; color: var(--ink-1); }
  .body { margin-top: 4px; color: var(--ink-2); font-size: 12.5px; line-height: 1.5; white-space: pre-wrap; word-break: break-word; }
  .item-actions { display: flex; justify-content: flex-end; gap: 6px; margin-top: 8px; }
  .empty { display: grid; place-items: center; height: 100%; color: var(--ink-3); font-size: 13px; }
</style>
