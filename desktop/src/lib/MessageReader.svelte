<script lang="ts">
  import MarkdownBody from './MarkdownBody.svelte';
  import { postMessage } from './post-json';
  import {
    servers, topicColor, priorityLabel,
    type Message,
  } from './stores/nsfy';

  export type StreamItem = Message & { topicName: string; server: string };

  let {
    item,
    onClose,
    onRead,
    onTrash,
    onJumpTopic,
  }: {
    item: StreamItem;
    onClose: () => void;
    onRead: (item: StreamItem) => void;
    onTrash: (item: StreamItem) => void;
    onJumpTopic: (topicName: string) => void;
  } = $props();

  let copied = $state(false);
  let replyText = $state('');
  let sending = $state(false);
  let replyFeedback = $state('');

  const serverLabel = $derived(
    $servers.find(s => s.url === item.server)?.name || item.server,
  );

  function fullClock(ts: number): string {
    return new Intl.DateTimeFormat('zh-CN', {
      year: 'numeric', month: '2-digit', day: '2-digit',
      hour: '2-digit', minute: '2-digit', second: '2-digit',
    }).format(new Date(ts * 1000));
  }

  function copyBody() {
    navigator.clipboard.writeText(item.message || item.title).catch(() => {});
    copied = true;
    setTimeout(() => { copied = false; }, 1300);
  }

  async function sendQuickReply() {
    if (!replyText.trim() || sending) return;
    sending = true;
    replyFeedback = '';
    try {
      await postMessage(item.server, item.topicName, {
        title: item.title ? `Re: ${item.title}` : '',
        message: replyText.trim(),
        priority: 3,
        tags: [],
        category: item.category || [],
        popup: false,
        bypassDnd: false,
      });
      replyText = '';
      replyFeedback = '已发送';
      setTimeout(() => { replyFeedback = ''; }, 1800);
    } catch {
      replyFeedback = '发送失败，请检查网络连接';
    } finally {
      sending = false;
    }
  }
</script>

<!-- svelte-ignore a11y_no_static_element_interactions -->
<div
  class="drawer-backdrop"
  onclick={(e) => { if (e.target === e.currentTarget) onClose(); }}
  onkeydown={(e) => { if (e.key === 'Escape') onClose(); }}
>
  <aside class="drawer-sheet" aria-label="消息详情">
    <!-- Clean Single-Surface Header (no nested boxes) -->
    <header class="drawer-head">
      <div class="head-main">
        <h2>{item.title || `${item.topicName} 推送消息`}</h2>
        <div class="head-meta">
          <button type="button" class="ch-link" onclick={() => { onJumpTopic(item.topicName); onClose(); }}>
            <span class="dot" style="background:{topicColor(item.topicName)}"></span>
            <span translate="no">{item.topicName}</span>
          </button>
          <span>·</span>
          <span>{serverLabel}</span>
          <span>·</span>
          <span>{fullClock(item.time)}</span>
        </div>
      </div>
      <button type="button" class="close-btn" aria-label="关闭详情" onclick={onClose}>×</button>
    </header>

    <!-- Action Bar -->
    <div class="sub-bar">
      <div class="props">
        <span>{priorityLabel(item.priority)} (P{item.priority})</span>
        {#if item.category?.length}
          <span class="prop-sep">·</span>
          <span>{item.category.join(' / ')}</span>
        {/if}
        {#if item.bypassDnd}
          <span class="prop-sep">·</span>
          <span>穿透勿扰</span>
        {/if}
      </div>

      <div class="sub-actions">
        <button type="button" class="btn-xs" onclick={copyBody}>{copied ? '已复制' : '复制全文'}</button>
        {#if !item.read}
          <button type="button" class="btn-xs" onclick={() => onRead(item)}>标为已读</button>
        {/if}
        <button type="button" class="btn-xs danger" onclick={() => { onTrash(item); onClose(); }}>回收</button>
      </div>
    </div>

    <!-- Clean Un-nested Reading Surface (measure <= 68ch per Impeccable typeset) -->
    <div class="drawer-body">
      <div class="prose-measure">
        <MarkdownBody source={item.message} />

        {#if item.tags.length > 0}
          <div class="tag-row">
            {#each item.tags as tag}
              <span class="tag-chip" translate="no">#{tag}</span>
            {/each}
          </div>
        {/if}
      </div>
    </div>

    <!-- Inline Reply Bar -->
    <footer class="drawer-foot">
      <input
        aria-label={`回复 ${item.topicName}`}
        type="text"
        name="reply"
        autocomplete="off"
        placeholder={`快速向“${item.topicName}”回复一条消息…`}
        bind:value={replyText}
        onkeydown={(e) => { if (e.key === 'Enter') { e.preventDefault(); void sendQuickReply(); } }}
      />
      {#if replyFeedback}
        <span class="fb" aria-live="polite">{replyFeedback}</span>
      {/if}
      <button type="button" class="btn-primary" disabled={!replyText.trim() || sending} onclick={sendQuickReply}>
        发送
      </button>
    </footer>
  </aside>
</div>

<style>
  .drawer-sheet {
    width: 540px;
  }

  .drawer-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 12px;
    padding: 20px 24px 14px;
    border-bottom: 1px solid var(--line);
  }
  .head-main { min-width: 0; }
  .head-main h2 {
    font-size: 16.5px;
    font-weight: 600;
    color: var(--ink-1);
    line-height: 1.35;
  }
  .head-meta {
    display: flex;
    align-items: center;
    gap: 7px;
    flex-wrap: wrap;
    margin-top: 6px;
    font-size: 12px;
    color: var(--ink-3);
    font-variant-numeric: tabular-nums;
  }
  .ch-link {
    display: inline-flex;
    align-items: center;
    gap: 5px;
    border: none;
    background: transparent;
    color: var(--ink-1);
    font: inherit;
    font-weight: 500;
    cursor: pointer;
  }
  .ch-link:hover { color: var(--accent); }
  .dot { width: 7px; height: 7px; border-radius: 50%; }

  .close-btn {
    width: 28px; height: 28px;
    border: none; border-radius: 6px;
    background: transparent; color: var(--ink-3);
    font-size: 20px; line-height: 1;
    cursor: pointer; display: grid; place-items: center;
    flex-shrink: 0;
  }
  .close-btn:hover { background: var(--bg-subtle); color: var(--ink-1); }

  .sub-bar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
    padding: 9px 24px;
    background: #fafbfc;
    border-bottom: 1px solid var(--line);
    font-size: 12px;
    color: var(--ink-3);
  }
  .props {
    display: flex;
    align-items: center;
    gap: 6px;
    min-width: 0;
    overflow: hidden;
  }
  .prop-sep { color: var(--ink-4); }

  .sub-actions { display: flex; gap: 6px; flex-shrink: 0; }
  .btn-xs {
    height: 26px; padding: 0 10px;
    border-radius: 5px; border: 1px solid var(--line-strong);
    background: var(--bg-sheet); color: var(--ink-2);
    font: inherit; font-size: 12px; font-weight: 500; cursor: pointer;
    transition: background-color 120ms ease, color 120ms ease;
  }
  .btn-xs:hover { background: var(--bg-subtle); color: var(--ink-1); }
  .btn-xs.danger { color: var(--danger-ink); border-color: #fecaca; }
  .btn-xs.danger:hover { background: var(--danger-soft); }

  .drawer-body {
    flex: 1;
    min-height: 0;
    overflow-y: auto;
    overscroll-behavior: contain;
    padding: 22px 24px 28px;
    background: var(--bg-sheet);
  }
  .prose-measure {
    max-width: 65ch;
  }

  .tag-row {
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
    margin-top: 18px;
    padding-top: 14px;
    border-top: 1px solid var(--line-row);
  }
  .tag-chip {
    font-family: var(--font-mono);
    font-size: 11.5px;
    color: var(--ink-3);
    padding: 2px 8px;
    border-radius: 5px;
    background: var(--bg-subtle);
  }

  .drawer-foot {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 12px 24px;
    background: #fafbfc;
    border-top: 1px solid var(--line);
  }
  .drawer-foot input {
    flex: 1;
    height: 32px;
    padding: 0 11px;
    border-radius: var(--r-xs);
    border: 1px solid var(--line-strong);
    background: var(--bg-sheet);
    color: var(--ink-1);
    font: inherit;
    font-size: 12.5px;
  }
  .fb { font-size: 12px; color: var(--ok-ink); }
</style>
