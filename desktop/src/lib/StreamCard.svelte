<script lang="ts">
  import MarkdownBody from './MarkdownBody.svelte';
  import type { StreamItem } from './MessageReader.svelte';
  import {
    servers, fmtTime, topicTheme, extractFirstCodeBlock,
  } from './stores/nsfy';

  let {
    msg,
    selected = false,
    selecting = false,
    checked = false,
    onToggleCheck,
    onJumpTopic,
    onInspect,
    onRead,
    onTrash,
  }: {
    msg: StreamItem;
    selected?: boolean;
    selecting?: boolean;
    checked?: boolean;
    onToggleCheck: () => void;
    onJumpTopic?: (name: string) => void;
    onInspect: () => void;
    onRead: () => void;
    onTrash: () => void;
  } = $props();

  let copiedKind = $state<'none' | 'code' | 'body'>('none');
  let expanded = $state(false);

  const theme = $derived(topicTheme(msg.topicName));
  const codeBlock = $derived(extractFirstCodeBlock(msg.message));
  const serverName = $derived($servers.find(s => s.url === msg.server)?.name || msg.server);
  const lineCount = $derived((msg.message || '').split('\n').length);
  const needsCollapse = $derived(lineCount > 11 || (msg.message || '').length > 520);
  const displaySource = $derived(
    needsCollapse && !expanded
      ? msg.message.split('\n').slice(0, 8).join('\n') + '\n…'
      : msg.message,
  );

  const exactHm = $derived.by(() => {
    const d = new Date(msg.time * 1000);
    return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`;
  });

  async function copyText(kind: 'code' | 'body', text: string) {
    try {
      await navigator.clipboard.writeText(text);
      copiedKind = kind;
      setTimeout(() => { if (copiedKind === kind) copiedKind = 'none'; }, 1500);
    } catch {}
  }
</script>

<article
  class="msg-card"
  class:urgent={msg.priority >= 5}
  class:high={msg.priority === 4}
  class:is-selected={selected}
>
  <div class="card-top">
    <div class="src-cluster">
      {#if selecting}
        <label class="chk-wrap">
          <input
            type="checkbox"
            aria-label={`选择 ${msg.title || msg.topicName}`}
            {checked}
            onchange={onToggleCheck}
          />
        </label>
      {/if}

      <button
        type="button"
        class="src-pill"
        style="background:{theme.bg};color:{theme.fg}"
        onclick={() => onJumpTopic?.(msg.topicName)}
      >
        # {msg.topicName}
      </button>

      {#if msg.priority >= 5}
        <span class="pri-pill p5">
          紧急 P5{msg.bypassDnd ? ' · 穿透勿扰' : ''}
        </span>
      {:else if msg.priority === 4}
        <span class="pri-pill p4">高优 P4</span>
      {/if}

      <span class="origin-meta">
        {#if msg.category?.length}
          {msg.category.join(' / ')} ·
        {/if}
        {serverName}
      </span>
    </div>

    <div class="time-meta">
      {#if !msg.read}
        <span class="unread-dot" title="未读"></span>
      {/if}
      <span>{fmtTime(msg.time)}{fmtTime(msg.time) === '刚刚' ? ` (${exactHm})` : ''}</span>
      {#if msg.read}
        <span class="read-lbl">· 已读</span>
      {/if}
    </div>
  </div>

  {#if msg.title}
    <h3 class="card-title">{msg.title}</h3>
  {/if}

  <div class="card-prose">
    <MarkdownBody source={displaySource} />
    {#if needsCollapse}
      <button type="button" class="expand-link" onclick={() => expanded = !expanded}>
        {expanded ? '收起长文' : `展开完整内容（共 ${lineCount} 行）`}
      </button>
    {/if}
  </div>

  <footer class="card-foot">
    <div class="tag-list">
      {#if msg.tags?.length}
        <span>标签：</span>
        {#each msg.tags as tag}
          <span class="tag-item" translate="no">#{tag}</span>
        {/each}
      {:else}
        <span class="muted-meta">P{msg.priority} 实时推送</span>
      {/if}
    </div>

    <div class="foot-actions">
      {#if codeBlock}
        <button
          type="button"
          class="mini-act code"
          onclick={() => copyText('code', codeBlock)}
        >
          {copiedKind === 'code' ? '已复制代码' : '复制代码'}
        </button>
      {/if}
      <button
        type="button"
        class="mini-act"
        onclick={() => copyText('body', msg.title ? `${msg.title}\n\n${msg.message}` : msg.message)}
      >
        {copiedKind === 'body' ? '已复制' : '复制全文'}
      </button>
      {#if !msg.read}
        <button type="button" class="mini-act" onclick={onRead}>标为已读</button>
      {/if}
      <button type="button" class="mini-act" onclick={onInspect}>详情 / 回复</button>
      <button type="button" class="mini-act danger" onclick={onTrash}>回收</button>
    </div>
  </footer>
</article>

<style>
  .msg-card {
    border-radius: var(--r-lg);
    background: var(--bg-sheet);
    box-shadow: var(--shadow-card);
    padding: 14px 16px;
    display: flex;
    flex-direction: column;
    gap: 8px;
    transition: box-shadow 140ms ease;
  }
  .msg-card.urgent {
    background: linear-gradient(180deg, #fffafa 0%, #ffffff 42%);
    box-shadow: 0 3px 10px -2px rgba(220, 38, 38, 0.08), 0 0 0 1px rgba(220, 38, 38, 0.20);
  }
  .msg-card.high {
    box-shadow: 0 2px 6px rgba(15, 23, 42, 0.05), 0 0 0 1px rgba(217, 119, 6, 0.22);
  }
  .msg-card.is-selected {
    box-shadow: 0 4px 12px -2px rgba(43, 89, 195, 0.12), 0 0 0 1.5px var(--accent);
  }

  .card-top {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
    flex-wrap: wrap;
    font-size: 12px;
  }
  .src-cluster {
    display: flex;
    align-items: center;
    gap: 7px;
    flex-wrap: wrap;
    min-width: 0;
  }
  .chk-wrap { display: inline-flex; align-items: center; cursor: pointer; }
  .chk-wrap input { width: 15px; height: 15px; accent-color: var(--accent); cursor: pointer; }

  .src-pill {
    padding: 2px 8px;
    border-radius: 5px;
    border: none;
    font-weight: 600;
    font-size: 11.5px;
    cursor: pointer;
    transition: filter 120ms ease;
  }
  .src-pill:hover { filter: brightness(0.96); }

  .pri-pill {
    padding: 2px 8px;
    border-radius: 5px;
    font-weight: 600;
    font-size: 11.5px;
  }
  .pri-pill.p5 { background: #fef2f2; color: #dc2626; }
  .pri-pill.p4 { background: #fef3c7; color: #b45309; }

  .origin-meta { color: var(--ink-3); font-size: 12px; }
  .time-meta {
    display: inline-flex;
    align-items: center;
    gap: 5px;
    color: var(--ink-3);
    font-size: 12px;
    flex-shrink: 0;
  }
  .unread-dot {
    width: 6.5px; height: 6.5px; border-radius: 50%; background: var(--accent);
  }
  .read-lbl { color: var(--ink-4); }

  .card-title {
    font-size: 14.5px;
    font-weight: 600;
    color: var(--ink-1);
    line-height: 1.38;
    letter-spacing: -0.01em;
  }
  .card-prose { display: flex; flex-direction: column; gap: 4px; }
  .expand-link {
    align-self: flex-start; border: none; background: transparent;
    color: var(--accent); font-size: 12px; font-weight: 500; cursor: pointer; padding: 2px 0;
  }

  .card-foot {
    padding-top: 7px;
    border-top: 1px solid var(--line-row);
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
    flex-wrap: wrap;
    font-size: 11.5px;
    color: var(--ink-3);
  }
  .tag-list { display: flex; align-items: center; gap: 6px; flex-wrap: wrap; }
  .tag-item { color: var(--ink-3); }
  .muted-meta { color: var(--ink-4); }

  .foot-actions { display: flex; align-items: center; gap: 5px; flex-wrap: wrap; margin-left: auto; }
  .mini-act {
    height: 24px; padding: 0 9px; border-radius: 5px; border: none;
    background: var(--bg-inset); color: var(--ink-2);
    font-size: 11.5px; font-weight: 500; cursor: pointer;
    transition: background-color 120ms ease, color 120ms ease, transform 120ms var(--ease-out);
  }
  .mini-act:hover { background: #e2e8f0; color: var(--ink-1); }
  .mini-act:active { transform: scale(0.97); }
  .mini-act.code { background: var(--accent-soft); color: var(--accent); font-weight: 600; }
  .mini-act.code:hover { background: #dbe7ff; }
  .mini-act.danger:hover { background: var(--danger-soft); color: var(--danger-ink); }
</style>
