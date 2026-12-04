<script lang="ts">
  import SubscribePopover from './SubscribePopover.svelte';
  import {
    topics, trash, fmtTime, newestFirst, topicTheme, plainSnippet,
  } from './stores/nsfy';

  export type NavView =
    | { kind: 'all' }
    | { kind: 'unread' }
    | { kind: 'urgent' }
    | { kind: 'topic'; name: string }
    | { kind: 'settings' };

  let {
    view,
    searchText = $bindable(''),
    onSelect,
    onAddTopic,
    onUnsubscribe,
    onOpenTrash,
  }: {
    view: NavView;
    searchText?: string;
    onSelect: (next: NavView) => void;
    onAddTopic: (server: string, name: string) => void;
    onUnsubscribe: (server: string, name: string) => void;
    onOpenTrash: () => void;
  } = $props();

  let showAdd = $state(false);
  const totalUnread = $derived($topics.reduce((n, t) => n + t.unread, 0));
  const urgentCount = $derived(
    $topics.reduce((n, t) => n + t.messages.filter(m => m.priority >= 4 && !m.read).length, 0),
  );

  const latestGlobal = $derived.by(() => {
    let best: { topic: string; text: string; time: number } | null = null;
    for (const t of $topics) {
      const top = newestFirst(t.messages)[0];
      if (top && (!best || top.time > best.time)) {
        best = { topic: t.name, text: top.title || plainSnippet(top.message, 36), time: top.time };
      }
    }
    return best;
  });

  const filteredTopics = $derived.by(() => {
    const q = searchText.trim().toLowerCase();
    if (!q) return $topics;
    return $topics.filter(t =>
      t.name.toLowerCase().includes(q)
      || t.messages.some(m =>
        (m.title || '').toLowerCase().includes(q) || (m.message || '').toLowerCase().includes(q)),
    );
  });
</script>

<aside class="roster" aria-label="频道会话列表">
  <div class="roster-head">
    <div class="brand-bar">
      <div class="brand-left">
        <span class="brand-mark" aria-hidden="true">信</span>
        <span class="brand-title">信鸽频道流</span>
      </div>
      <div class="head-pills">
        {#if $trash.length > 0}
          <button type="button" class="top-chip" title="回收站" onclick={onOpenTrash}>回收 {$trash.length}</button>
        {/if}
        <button
          type="button"
          class="top-chip"
          class:active={view.kind === 'settings'}
          onclick={() => onSelect(view.kind === 'settings' ? { kind: 'all' } : { kind: 'settings' })}
        >设置</button>
      </div>
    </div>

    <div class="search-box">
      <svg aria-hidden="true" width="13" height="13" viewBox="0 0 16 16" fill="none">
        <circle cx="7.2" cy="7.2" r="4.6" stroke="currentColor" stroke-width="1.5"/>
        <path d="m10.8 10.8 2.7 2.7" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/>
      </svg>
      <input aria-label="搜索频道或历史消息" type="search" name="search" autocomplete="off" placeholder="搜索频道或历史消息… (/)" bind:value={searchText} />
      {#if searchText}
        <button type="button" class="clear-x" aria-label="清除搜索" onclick={() => searchText = ''}>×</button>
      {/if}
    </div>

    <div class="quick-strip">
      <button type="button" class="q-pill" class:on={view.kind === 'unread'} onclick={() => onSelect({ kind: 'unread' })}>
        未读 {#if totalUnread > 0}<b>{totalUnread}</b>{/if}
      </button>
      <button type="button" class="q-pill" class:on={view.kind === 'urgent'} onclick={() => onSelect({ kind: 'urgent' })}>
        告警 {#if urgentCount > 0}<b class="red">{urgentCount}</b>{/if}
      </button>
      <button type="button" class="q-pill" onclick={onOpenTrash}>回收站</button>
      <button type="button" class="q-pill add" onclick={() => showAdd = !showAdd}>+ 订阅</button>
    </div>

    {#if showAdd}
      <SubscribePopover onAdd={onAddTopic} onClose={() => showAdd = false} />
    {/if}
  </div>

  <div class="conv-scroll" role="list">
    <button type="button" class="conv-row" class:active={view.kind === 'all'} onclick={() => onSelect({ kind: 'all' })}>
      <span class="conv-avatar" style="background:#dbe7ff;color:#2b59c3" aria-hidden="true">全</span>
      <span class="conv-body">
        <span class="conv-r1">
          <span class="conv-name">全部聚合实时流</span>
          {#if latestGlobal}<span class="conv-time">{fmtTime(latestGlobal.time)}</span>{/if}
        </span>
        <span class="conv-r2">
          <span class="conv-snip">{latestGlobal ? `${latestGlobal.topic}: ${latestGlobal.text}` : '实时汇聚所有已订阅频道'}</span>
          {#if totalUnread > 0}<span class="conv-badge">{totalUnread}</span>{/if}
        </span>
      </span>
    </button>

    {#each filteredTopics as t (t.server + '/' + t.name)}
      {@const active = view.kind === 'topic' && view.name === t.name}
      {@const theme = topicTheme(t.name)}
      {@const topMsg = newestFirst(t.messages)[0]}
      {@const hasUrgentUnread = t.messages.some(m => !m.read && m.priority >= 4)}
      <div class="conv-wrap" role="listitem">
        <button type="button" class="conv-row" class:active onclick={() => onSelect({ kind: 'topic', name: t.name })}>
          <span class="conv-avatar" style="background:{theme.bg};color:{theme.fg}" aria-hidden="true">{theme.glyph}</span>
          <span class="conv-body">
            <span class="conv-r1">
              <span class="conv-name" translate="no">
                # {t.name}
                <i class="conn-dot" class:live={t.connected} title={t.connected ? '实时在线' : '未连接'}></i>
              </span>
              {#if topMsg}<span class="conv-time">{fmtTime(topMsg.time)}</span>{/if}
            </span>
            <span class="conv-r2">
              <span class="conv-snip">{topMsg ? (topMsg.title || plainSnippet(topMsg.message, 40)) : '等待新推送消息…'}</span>
              {#if t.unread > 0}<span class="conv-badge" class:red={hasUrgentUnread}>{t.unread}</span>{/if}
            </span>
          </span>
        </button>
        <button
          type="button"
          class="unsub-btn"
          aria-label={`退订 ${t.name}`}
          title="退订此频道"
          onclick={() => { if (confirm(`退订频道“${t.name}”？本地消息将被清除。`)) onUnsubscribe(t.server, t.name); }}
        >×</button>
      </div>
    {:else}
      <div class="empty-tip">未找到匹配的订阅频道</div>
    {/each}
  </div>
</aside>

<style>
  .roster { width: 268px; flex-shrink: 0; background: var(--bg-list); border-right: 1px solid var(--line); display: flex; flex-direction: column; user-select: none; }
  .roster-head { padding: 13px 13px 10px; border-bottom: 1px solid var(--line); display: flex; flex-direction: column; gap: 9px; }
  .brand-bar { display: flex; align-items: center; justify-content: space-between; }
  .brand-left { display: flex; align-items: center; gap: 8px; }
  .brand-mark { width: 26px; height: 26px; border-radius: 7px; background: var(--accent); color: #fff; display: grid; place-items: center; font-weight: 600; font-size: 13px; }
  .brand-title { font-size: 15px; font-weight: 600; color: var(--ink-1); letter-spacing: -0.01em; }
  .head-pills { display: flex; gap: 5px; }
  .top-chip { height: 25px; padding: 0 9px; border-radius: 6px; border: none; background: var(--bg-inset); color: var(--ink-3); font-size: 12px; font-weight: 500; cursor: pointer; }
  .top-chip:hover { color: var(--ink-1); background: #e2e8f0; }
  .top-chip.active { background: var(--accent-soft); color: var(--accent); font-weight: 600; }
  .search-box { height: 32px; border-radius: var(--r-sm); background: var(--bg-inset); padding: 0 9px; display: flex; align-items: center; gap: 7px; color: var(--ink-3); }
  .search-box input { flex: 1; min-width: 0; border: none; background: transparent; font-size: 12.5px; color: var(--ink-1); outline: none; }
  .search-box input::placeholder { color: var(--ink-3); }
  .search-box input::-webkit-search-cancel-button { display: none; }
  .search-box:focus-within { box-shadow: 0 0 0 1.5px var(--accent); background: #fff; }
  .clear-x { border: none; background: transparent; color: var(--ink-3); font-size: 14px; cursor: pointer; }
  .quick-strip { display: flex; align-items: center; gap: 5px; flex-wrap: wrap; }
  .q-pill { height: 24px; padding: 0 8px; border-radius: 6px; border: none; background: var(--bg-subtle); color: var(--ink-3); font-size: 11.5px; font-weight: 500; cursor: pointer; display: inline-flex; align-items: center; gap: 4px; }
  .q-pill:hover { background: #e2e8f0; color: var(--ink-1); }
  .q-pill.on { background: var(--accent-soft); color: var(--accent); font-weight: 600; }
  .q-pill.add { margin-left: auto; color: var(--accent); background: var(--accent-soft); font-weight: 600; }
  .q-pill b { font-weight: 600; color: var(--accent); }
  .q-pill b.red { color: var(--danger); }
  .conv-scroll { flex: 1; min-height: 0; padding: 8px; overflow-y: auto; overscroll-behavior: contain; display: flex; flex-direction: column; gap: 3px; }
  .conv-wrap { position: relative; display: flex; align-items: center; }
  .conv-row { width: 100%; padding: 9px 10px; border-radius: var(--r-md); border: none; background: transparent; text-align: left; cursor: pointer; display: flex; align-items: center; gap: 10px; transition: background-color 120ms ease; }
  .conv-row:hover { background: var(--bg-hover); }
  .conv-row.active { background: var(--bg-selected); }
  .conv-avatar { width: 38px; height: 38px; border-radius: 10px; flex-shrink: 0; display: grid; place-items: center; font-size: 14px; font-weight: 600; }
  .conv-body { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 2px; }
  .conv-r1 { display: flex; align-items: center; justify-content: space-between; gap: 6px; }
  .conv-name { font-size: 13.5px; font-weight: 600; color: var(--ink-1); display: inline-flex; align-items: center; gap: 5px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
  .conn-dot { width: 6px; height: 6px; border-radius: 50%; background: var(--ink-4); display: inline-block; }
  .conn-dot.live { background: #16a34a; }
  .conv-time { font-size: 11px; color: var(--ink-3); flex-shrink: 0; }
  .conv-r2 { display: flex; align-items: center; justify-content: space-between; gap: 6px; }
  .conv-snip { font-size: 12px; color: var(--ink-3); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
  .conv-badge { padding: 0 6px; height: 18px; border-radius: 999px; background: var(--accent); color: #fff; font-size: 11px; font-weight: 600; display: inline-flex; align-items: center; flex-shrink: 0; }
  .conv-badge.red { background: var(--danger); }
  .unsub-btn { position: absolute; right: 6px; top: 6px; width: 18px; height: 18px; border-radius: 5px; border: none; background: rgba(255,255,255,0.9); color: var(--ink-3); font-size: 13px; display: grid; place-items: center; cursor: pointer; opacity: 0; transition: opacity 120ms ease; }
  .conv-wrap:hover .unsub-btn, .conv-wrap:focus-within .unsub-btn { opacity: 1; }
  .unsub-btn:hover { background: var(--danger-soft); color: var(--danger); }
  .empty-tip { padding: 24px 12px; text-align: center; font-size: 12px; color: var(--ink-3); }
</style>
