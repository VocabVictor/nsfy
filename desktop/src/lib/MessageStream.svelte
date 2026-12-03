<script lang="ts">
  import StreamCard from './StreamCard.svelte';
  import type { StreamItem } from './MessageReader.svelte';
  import { categoryOptions, messageKey, extractFirstCodeBlock } from './stores/nsfy';
  import { queryMessages, type MessageSort, type ReadFilter } from './message-query';

  let {
    title,
    subtitle = '',
    items,
    searchText = $bindable(''),
    selectedKey,
    onSelect,
    onJumpTopic,
    onReadMany,
    onTrashMany,
    onMarkAllRead,
    onClearView,
    onOpenPublish,
  }: {
    title: string;
    subtitle?: string;
    items: StreamItem[];
    searchText?: string;
    selectedKey: string | null;
    onSelect: (item: StreamItem) => void;
    onJumpTopic?: (name: string) => void;
    onReadMany: (items: StreamItem[]) => void;
    onTrashMany: (items: StreamItem[]) => void;
    onMarkAllRead: () => void;
    onClearView: () => void;
    onOpenPublish: () => void;
  } = $props();

  let segFilter = $state<'all' | 'unread' | 'code' | 'urgent'>('all');
  let sort = $state<MessageSort>('newest');
  let selectedCategory = $state('');
  let catMenuOpen = $state(false);
  let selecting = $state(false);
  let checkedKeys = $state<string[]>([]);

  function itemKey(item: StreamItem): string {
    return messageKey({ server: item.server, topic: item.topicName, id: item.id });
  }

  const unreadCount = $derived(items.filter(m => !m.read).length);
  const categories = $derived(categoryOptions(items));

  $effect(() => {
    if (selectedCategory && !categories.some(c => c.path === selectedCategory)) {
      selectedCategory = '';
    }
  });

  const visible = $derived.by<StreamItem[]>(() => {
    const read: ReadFilter = segFilter === 'unread' ? 'unread' : 'all';
    const base = queryMessages(items, {
      text: searchText,
      read,
      priority: 'all',
      time: 'all',
      delivery: 'all',
      category: selectedCategory,
      sort,
    });
    if (segFilter === 'urgent') return base.filter(m => m.priority >= 4);
    if (segFilter === 'code') return base.filter(m => Boolean(extractFirstCodeBlock(m.message)));
    return base;
  });

  const checkedSet = $derived(new Set(checkedKeys));
  const checkedItems = $derived(visible.filter(m => checkedSet.has(itemKey(m))));

  function toggleCheck(item: StreamItem) {
    const k = itemKey(item);
    checkedKeys = checkedSet.has(k) ? checkedKeys.filter(x => x !== k) : [...checkedKeys, k];
  }

  function resetFilters() {
    searchText = '';
    segFilter = 'all';
    selectedCategory = '';
    sort = 'newest';
  }
</script>

<svelte:window onclick={() => { if (catMenuOpen) catMenuOpen = false; }} />

<main class="center-stream">
  <!-- Sticky Translucent Mist Header -->
  <header class="center-bar">
    <div class="bar-titles">
      <h1>{title}</h1>
      {#if subtitle}
        <span class="bar-sub">{subtitle}</span>
      {/if}
    </div>

    <div class="bar-controls">
      <div class="seg-track" role="tablist" aria-label="消息流筛选">
        <button type="button" role="tab" aria-selected={segFilter === 'all'} class="seg-btn" class:active={segFilter === 'all'} onclick={() => segFilter = 'all'}>全部</button>
        <button type="button" role="tab" aria-selected={segFilter === 'unread'} class="seg-btn" class:active={segFilter === 'unread'} onclick={() => segFilter = 'unread'}>仅未读</button>
        <button type="button" role="tab" aria-selected={segFilter === 'code'} class="seg-btn" class:active={segFilter === 'code'} onclick={() => segFilter = 'code'}>含代码块</button>
        <button type="button" role="tab" aria-selected={segFilter === 'urgent'} class="seg-btn" class:active={segFilter === 'urgent'} onclick={() => segFilter = 'urgent'}>告警</button>
      </div>

      {#if categories.length > 0}
        <div class="pop-wrap">
          <button
            type="button"
            class="btn-soft"
            onclick={(e) => { e.stopPropagation(); catMenuOpen = !catMenuOpen; }}
          >
            <span>{selectedCategory || '全部分类'}</span>
            <span class="chev">▾</span>
          </button>
          {#if catMenuOpen}
            <!-- svelte-ignore a11y_no_static_element_interactions -->
            <div class="pop-menu" onclick={(e) => e.stopPropagation()} onkeydown={(e) => { if (e.key === 'Escape') catMenuOpen = false; }}>
              <button type="button" class="pop-item" class:on={!selectedCategory} onclick={() => { selectedCategory = ''; catMenuOpen = false; }}>全部分类</button>
              {#each categories as cat}
                <button type="button" class="pop-item" class:on={selectedCategory === cat.path} onclick={() => { selectedCategory = cat.path; catMenuOpen = false; }}>
                  {cat.path}
                </button>
              {/each}
            </div>
          {/if}
        </div>
      {/if}

      <button
        type="button"
        class="btn-soft"
        onclick={() => { selecting = !selecting; if (!selecting) checkedKeys = []; }}
      >
        {selecting ? '退出批量' : '批量'}
      </button>

      <button type="button" class="btn-soft" disabled={unreadCount === 0} onclick={onMarkAllRead}>
        全部标为已读
      </button>

      <button type="button" class="btn-primary mobile-pub" onclick={onOpenPublish}>
        + 发布
      </button>
    </div>
  </header>

  {#if selecting}
    <div class="batch-bar" aria-live="polite">
      <span>已选择 <b>{checkedItems.length}</b> 条消息</span>
      <div class="batch-acts">
        <button type="button" class="btn-soft" onclick={() => {
          const all = visible.map(itemKey);
          checkedKeys = checkedItems.length === visible.length ? [] : all;
        }}>
          {checkedItems.length === visible.length && visible.length > 0 ? '取消全选' : '全选当前列表'}
        </button>
        <button type="button" class="btn-soft" disabled={!checkedItems.length} onclick={() => { onReadMany(checkedItems); checkedKeys = []; }}>标为已读</button>
        <button type="button" class="btn-soft danger-txt" disabled={!checkedItems.length} onclick={() => {
          if (confirm(`将选中的 ${checkedItems.length} 条消息移入回收站？`)) {
            onTrashMany(checkedItems); checkedKeys = [];
          }
        }}>移入回收站</button>
        <button type="button" class="btn-soft danger-txt" disabled={!items.length} onclick={onClearView}>清空视图</button>
      </div>
    </div>
  {/if}

  <div class="stream-scroll">
    {#if visible.length === 0}
      <div class="empty-box">
        <p class="empty-h">{items.length === 0 ? '当前频道还没有推送消息' : '没有符合筛选条件的消息'}</p>
        <p class="empty-p">
          {items.length === 0 ? '可在右侧“快速发布消息”面板直接发送一条测试消息' : '可清除搜索关键词或切换上方筛选标签'}
        </p>
        {#if items.length > 0 || searchText || segFilter !== 'all' || selectedCategory}
          <button type="button" class="btn-soft" onclick={resetFilters}>重置筛选条件</button>
        {/if}
      </div>
    {:else}
      {#each visible as msg (itemKey(msg))}
        {@const k = itemKey(msg)}
        <StreamCard
          {msg}
          selected={selectedKey === k}
          {selecting}
          checked={checkedSet.has(k)}
          onToggleCheck={() => toggleCheck(msg)}
          {onJumpTopic}
          onInspect={() => onSelect(msg)}
          onRead={() => onReadMany([msg])}
          onTrash={() => onTrashMany([msg])}
        />
      {/each}
    {/if}
  </div>
</main>

<style>
  .center-stream { flex: 1; min-width: 0; background: var(--bg-mist); display: flex; flex-direction: column; overflow: hidden; }
  .center-bar { min-height: 52px; padding: 8px 20px; background: rgba(255, 255, 255, 0.88); backdrop-filter: blur(14px) saturate(160%); border-bottom: 1px solid var(--line); display: flex; align-items: center; justify-content: space-between; gap: 12px; flex-wrap: wrap; flex-shrink: 0; z-index: 10; }
  .bar-titles { display: flex; align-items: baseline; gap: 10px; min-width: 0; }
  .bar-titles h1 { font-size: 15.5px; font-weight: 600; color: var(--ink-1); letter-spacing: -0.01em; white-space: nowrap; }
  .bar-sub { font-size: 12px; color: var(--ink-3); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
  .bar-controls { display: flex; align-items: center; gap: 6px; flex-wrap: wrap; }
  .pop-wrap { position: relative; }
  .chev { font-size: 11px; color: var(--ink-3); }
  .pop-menu { position: absolute; right: 0; top: calc(100% + 6px); min-width: 160px; max-height: 260px; overflow-y: auto; padding: 5px; border-radius: var(--r-md); background: var(--bg-sheet); box-shadow: 0 10px 28px rgba(15, 23, 42, 0.14), 0 0 0 1px var(--line-strong); display: flex; flex-direction: column; gap: 2px; z-index: 30; }
  .pop-item { padding: 6px 10px; border-radius: 6px; border: none; background: transparent; text-align: left; font-size: 12px; color: var(--ink-2); cursor: pointer; }
  .pop-item:hover { background: var(--bg-inset); color: var(--ink-1); }
  .pop-item.on { background: var(--accent-soft); color: var(--accent); font-weight: 600; }
  .mobile-pub { display: none; height: 30px; padding: 0 11px; }
  .batch-bar { padding: 8px 20px; background: var(--accent-soft); border-bottom: 1px solid var(--accent-border); display: flex; align-items: center; justify-content: space-between; gap: 10px; font-size: 12px; color: var(--ink-2); }
  .batch-acts { display: flex; gap: 6px; flex-wrap: wrap; }
  .danger-txt { color: var(--danger-ink); }
  .stream-scroll { flex: 1; min-height: 0; padding: 16px 20px 22px; overflow-y: auto; overscroll-behavior: contain; display: flex; flex-direction: column; gap: 12px; }
  .empty-box { margin: auto 0; padding: 64px 20px; display: flex; flex-direction: column; align-items: center; gap: 8px; text-align: center; }
  .empty-h { font-size: 14.5px; font-weight: 600; color: var(--ink-1); }
  .empty-p { font-size: 12.5px; color: var(--ink-3); margin-bottom: 4px; }
  @media (max-width: 1080px) { .mobile-pub { display: inline-flex; } }
</style>
