<script lang="ts">
  import './app.css';
  import { get } from 'svelte/store';
  import { onMount } from 'svelte';
  import { isPermissionGranted, requestPermission } from '@tauri-apps/plugin-notification';
  import Sidebar, { type NavView } from './lib/Sidebar.svelte';
  import MessageStream from './lib/MessageStream.svelte';
  import MessageReader, { type StreamItem } from './lib/MessageReader.svelte';
  import PublishView from './lib/Publish.svelte';
  import Settings from './lib/Settings.svelte';
  import TrashModal from './lib/TrashModal.svelte';
  import { createTopicConnectionManager } from './lib/ws-manager';
  import { queueStateUpdates } from './lib/stores/state-sync-client';
  import { setStateSyncEmitter } from './lib/stores/state-events';
  import {
    topics, servers, activeTopic, layoutMode, doNotDisturb,
    loadState, addTopic, removeTopic, setConnected,
    markRead, markAllRead, markMessagesRead, clearMessages, clearAllMessages, clearTopicMessages,
    messageKey, setDoNotDisturb,
  } from './lib/stores/nsfy';

  let ready = $state(false);
  let view = $state<NavView>({ kind: 'all' });
  let searchText = $state('');
  let inspectedKey = $state<string | null>(null);
  let showPublishDrawer = $state(false);
  let showTrash = $state(false);
  let notifyPermission = $state(false);

  setStateSyncEmitter(queueStateUpdates);
  const conn = createTopicConnectionManager(() => notifyPermission);

  $effect(() => {
    let alive = true;
    loadState().finally(() => {
      if (!alive) return;
      const mode = get(layoutMode);
      const current = get(activeTopic);
      view = mode === 'split' && current && get(topics).some(t => t.name === current)
        ? { kind: 'topic', name: current }
        : { kind: 'all' };
      ready = true;
    });
    return () => { alive = false; };
  });

  function keyOf(item: StreamItem) {
    return messageKey({ server: item.server, topic: item.topicName, id: item.id });
  }
  function refOf(item: StreamItem) {
    return { server: item.server, topic: item.topicName, id: item.id };
  }

  const allItems = $derived<StreamItem[]>(
    $topics.flatMap(t => t.messages.map(m => ({ ...m, topicName: t.name, server: t.server }))),
  );
  const activeTopicObj = $derived.by(() => {
    if (view.kind !== 'topic') return null;
    const target = view.name;
    return $topics.find(t => t.name === target) ?? null;
  });
  const viewItems = $derived.by<StreamItem[]>(() => {
    if (view.kind === 'unread') return allItems.filter(m => !m.read);
    if (view.kind === 'urgent') return allItems.filter(m => m.priority >= 4);
    if (view.kind === 'topic') {
      const target = view.name;
      return allItems.filter(m => m.topicName === target);
    }
    return allItems;
  });
  const inspectedItem = $derived(
    inspectedKey ? (allItems.find(m => keyOf(m) === inspectedKey) ?? null) : null,
  );

  function focusOrOpenPublish() {
    if (window.innerWidth > 1080 && view.kind !== 'settings') {
      const area = document.getElementById('nsfy-quick-publish-body') as HTMLTextAreaElement | null;
      if (area) { area.focus(); return; }
    }
    showPublishDrawer = true;
  }

  onMount(() => {
    const syncDnd = (event: Event) => setDoNotDisturb((event as CustomEvent<boolean>).detail);
    const networkOffline = () => {
      conn.disconnectAll();
      for (const topic of get(topics)) setConnected(topic.name, topic.server, false);
    };
    const networkOnline = () => {
      conn.disconnectAll();
      for (const topic of get(topics)) void conn.connectTopic(topic.server, topic.name);
    };
    const onKeydown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        if (showPublishDrawer) { showPublishDrawer = false; return; }
        if (inspectedKey) { inspectedKey = null; return; }
        if (showTrash) { showTrash = false; return; }
      }
      const target = event.target as HTMLElement | null;
      const editing = target && (target.tagName === 'INPUT' || target.tagName === 'TEXTAREA' || target.tagName === 'SELECT' || target.isContentEditable);
      if (editing || event.ctrlKey || event.metaKey || event.altKey) return;

      if (event.key === '/') {
        const search = document.querySelector<HTMLInputElement>('input[type="search"]');
        if (search) { event.preventDefault(); search.focus(); search.select(); }
      } else if (event.key === 'n') {
        event.preventDefault();
        focusOrOpenPublish();
      } else if (event.key === 'd') {
        event.preventDefault();
        setDoNotDisturb(!get(doNotDisturb));
      }
    };
    window.addEventListener('nsfy-dnd-changed', syncDnd);
    window.addEventListener('offline', networkOffline);
    window.addEventListener('online', networkOnline);
    window.addEventListener('keydown', onKeydown);
    return () => {
      window.removeEventListener('nsfy-dnd-changed', syncDnd);
      window.removeEventListener('offline', networkOffline);
      window.removeEventListener('online', networkOnline);
      window.removeEventListener('keydown', onKeydown);
    };
  });

  (async () => {
    notifyPermission = await isPermissionGranted();
    if (!notifyPermission) notifyPermission = (await requestPermission()) === 'granted';
  })();

  const subscriptionKey = $derived($topics.map(t => `${t.server}::${t.name}`).join('|'));
  $effect(() => {
    subscriptionKey;
    for (const t of get(topics)) void conn.connectTopic(t.server, t.name);
    return () => conn.disconnectAll();
  });

  function handleAddTopic(server: string, name: string) {
    addTopic(server, name);
    void conn.connectTopic(server, name);
    selectView({ kind: 'topic', name });
  }

  function handleUnsubscribe(server: string, name: string) {
    conn.disconnectTopic(server, name);
    removeTopic(server, name);
    if (view.kind === 'topic' && view.name === name) view = { kind: 'all' };
  }

  function selectView(next: NavView) {
    view = next;
    inspectedKey = null;
    if (next.kind === 'topic') {
      $activeTopic = next.name;
      $layoutMode = 'split';
      const t = $topics.find(item => item.name === next.name);
      if (t) markRead(t.name, t.server);
    } else if (next.kind === 'all') {
      $layoutMode = 'timeline';
    }
  }

  function openInspector(item: StreamItem) {
    inspectedKey = keyOf(item);
    if (!item.read) markMessagesRead([refOf(item)]);
  }

  function handleMarkAllRead() {
    if (view.kind === 'topic' && activeTopicObj) markRead(activeTopicObj.name, activeTopicObj.server);
    else markAllRead();
  }

  function handleClearView() {
    if (view.kind === 'topic' && activeTopicObj) {
      if (confirm(`将「${activeTopicObj.name}」的全部消息移入回收站？`)) {
        clearTopicMessages(activeTopicObj.server, activeTopicObj.name);
      }
    } else if (confirm('将全部消息移入回收站？服务器内容不受影响。')) {
      clearAllMessages();
    }
  }

  const viewTitle = $derived(
    view.kind === 'all' ? '全部聚合实时流'
      : view.kind === 'unread' ? '未读消息流'
      : view.kind === 'urgent' ? '高优告警流'
      : view.kind === 'topic' ? `# ${view.name}`
      : '设置',
  );

  const viewSubtitle = $derived.by(() => {
    if (view.kind === 'topic' && activeTopicObj) {
      const srv = $servers.find(s => s.url === activeTopicObj.server)?.name || activeTopicObj.server;
      return `${srv} · ${activeTopicObj.connected ? '实时连接正常' : '连接重连中'} · 共 ${activeTopicObj.messages.length} 条推送`;
    }
    return `${$topics.filter(t => t.connected).length} 个活跃频道 · 支持直接阅读全文与复制命令`;
  });
</script>

{#if !ready}
  <div class="splash">正在加载信鸽频道流…</div>
{:else}
  <div class="app-shell">
    <Sidebar
      {view}
      bind:searchText
      onSelect={selectView}
      onAddTopic={handleAddTopic}
      onUnsubscribe={handleUnsubscribe}
      onOpenTrash={() => showTrash = true}
    />

    {#if view.kind === 'settings'}
      <Settings onsaved={() => view = { kind: 'all' }} />
    {:else}
      <MessageStream
        title={viewTitle}
        subtitle={viewSubtitle}
        items={viewItems}
        bind:searchText
        selectedKey={inspectedKey}
        onSelect={openInspector}
        onJumpTopic={(name) => selectView({ kind: 'topic', name })}
        onReadMany={(list) => markMessagesRead(list.map(refOf))}
        onTrashMany={(list) => clearMessages(list.map(refOf))}
        onMarkAllRead={handleMarkAllRead}
        onClearView={handleClearView}
        onOpenPublish={() => showPublishDrawer = true}
      />

      <PublishView
        docked={true}
        initialServer={view.kind === 'topic' ? activeTopicObj?.server : undefined}
        initialTopic={view.kind === 'topic' ? view.name : undefined}
      />
    {/if}

    {#if inspectedItem}
      <MessageReader
        item={inspectedItem}
        onClose={() => inspectedKey = null}
        onRead={(item) => markMessagesRead([refOf(item)])}
        onTrash={(item) => clearMessages([refOf(item)])}
        onJumpTopic={(name) => selectView({ kind: 'topic', name })}
      />
    {/if}

    {#if showPublishDrawer}
      <PublishView
        docked={false}
        initialServer={view.kind === 'topic' ? activeTopicObj?.server : inspectedItem?.server}
        initialTopic={view.kind === 'topic' ? view.name : inspectedItem?.topicName}
        onclose={() => showPublishDrawer = false}
      />
    {/if}

    {#if showTrash}
      <TrashModal onclose={() => showTrash = false} />
    {/if}
  </div>
{/if}

<style>
  .app-shell {
    display: flex;
    width: 100vw;
    height: 100vh;
    overflow: hidden;
    background: var(--bg-mist);
  }
</style>
