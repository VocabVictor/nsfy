<script lang="ts">
  import { invoke } from '@tauri-apps/api/core';
  import { getCurrentWindow } from '@tauri-apps/api/window';
  import { clearMessages, markMessagesRead, topicTheme } from './stores/nsfy';

  type PopupMsg = {
    id: string; topic: string; server: string; title: string; body: string;
    time: number; priority: number; read: boolean;
  };

  let messages = $state<PopupMsg[]>([]);
  let tab = $state<'receiving' | 'dnd'>('receiving');

  $effect(() => {
    invoke<PopupMsg[] | null>('get_pending_notification').then((content) => {
      if (content) messages = content;
    });
  });

  function fmtClock(ts: number): string {
    const diff = Date.now() - ts * 1000;
    if (diff < 60_000) return '刚刚';
    if (diff < 3600_000) return `${Math.floor(diff / 60_000)} 分钟前`;
    const d = new Date(ts * 1000);
    return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`;
  }

  function openApp() { invoke('focus_main_window'); }

  function dismiss(e: MouseEvent) {
    e.stopPropagation();
    getCurrentWindow().close();
  }

  function ref(message: PopupMsg) {
    return { server: message.server, topic: message.topic, id: message.id };
  }

  function markMessageRead(event: MouseEvent, message: PopupMsg) {
    event.stopPropagation();
    markMessagesRead([ref(message)]);
    message.read = true;
  }

  function trashMessage(event: MouseEvent, message: PopupMsg) {
    event.stopPropagation();
    clearMessages([ref(message)]);
    messages = messages.filter(item => item.id !== message.id
      || item.topic !== message.topic || item.server !== message.server);
    if (messages.length === 0) getCurrentWindow().close();
  }
</script>

<div class="panel">
  <div class="head">
    <div class="brand">
      <span class="brand-icon">信</span>
      信鸽提醒
    </div>
    <div class="tabs">
      <button type="button" class="tab" class:active={tab === 'receiving'} onclick={() => tab = 'receiving'}>最新</button>
      <button type="button" class="tab" class:active={tab === 'dnd'} onclick={() => tab = 'dnd'}>勿扰</button>
    </div>
    <button type="button" class="close-btn" onclick={dismiss} aria-label="关闭">×</button>
  </div>

  <div class="list">
    {#if tab === 'dnd'}
      <div class="dnd-note">勿扰模式下仅展示紧急穿透消息</div>
    {:else if messages.length === 0}
      <div class="dnd-note">暂无未处理提醒</div>
    {:else}
      {#each messages as m}
        {@const theme = topicTheme(m.topic)}
        <div class="row" onclick={openApp} role="button" tabindex="0"
          onkeydown={(e) => { if (e.key === 'Enter') openApp(); }}>
          <div class="row-top">
            <span class="src-pill" style="background:{theme.bg};color:{theme.fg}"># {m.topic}</span>
            {#if m.priority >= 4}
              <span class="pri" class:urgent={m.priority >= 5}>P{m.priority}</span>
            {/if}
            <span class="row-time">{fmtClock(m.time)}</span>
          </div>
          <div class="row-title">{m.title || m.topic}</div>
          {#if m.body}
            <div class="row-body">{m.body}</div>
          {/if}
          <div class="row-actions">
            {#if !m.read}
              <button type="button" onclick={(event) => markMessageRead(event, m)}>标为已读</button>
            {/if}
            <button type="button" class="trash" onclick={(event) => trashMessage(event, m)}>回收</button>
          </div>
        </div>
      {/each}
    {/if}
  </div>

  <button type="button" class="footer" onclick={openApp}>打开信鸽主窗口</button>
</div>

<style>
  :global(*) { margin: 0; padding: 0; box-sizing: border-box; }
  :global(body) {
    font-family: "Segoe UI Variable Text", "Segoe UI", -apple-system, "PingFang SC", "Microsoft YaHei UI", sans-serif;
    background: transparent;
    overflow: hidden;
    -webkit-font-smoothing: antialiased;
  }
  .panel {
    display: flex; flex-direction: column; width: 100%; height: 100vh;
    background: #ffffff; border: 1px solid rgba(15,23,42,0.09); border-radius: 14px;
    color: #0f172a; overflow: hidden;
    box-shadow: 0 14px 36px rgba(15, 23, 42, 0.14);
  }
  .head {
    display: flex; align-items: center; gap: 8px; padding: 10px 12px;
    background: #ffffff; border-bottom: 1px solid rgba(15,23,42,0.075);
  }
  .brand { display: flex; align-items: center; gap: 7px; font-size: 13px; font-weight: 600; }
  .brand-icon {
    width: 22px; height: 22px; border-radius: 6px;
    background: #2b59c3; color: #fff; display: grid; place-items: center; font-size: 11.5px; font-weight: 600;
  }
  .tabs { display: flex; gap: 2px; margin-left: auto; background: #e8eef5; padding: 2px; border-radius: 7px; }
  .tab {
    padding: 3px 9px; border-radius: 5px; border: none;
    background: transparent; color: #64748b; font-size: 11px; cursor: pointer; font-family: inherit;
  }
  .tab.active { background: #ffffff; color: #0f172a; font-weight: 600; box-shadow: 0 1px 2px rgba(15,23,42,0.07); }
  .close-btn {
    width: 22px; height: 22px; border: none; border-radius: 6px;
    background: transparent; color: #94a3b8; font-size: 16px; cursor: pointer;
  }
  .close-btn:hover { background: #f1f5f9; color: #0f172a; }

  .list { flex: 1; overflow-y: auto; padding: 9px; display: flex; flex-direction: column; gap: 7px; background: #eef2f6; }
  .row {
    padding: 10px 12px; border-radius: 10px; cursor: pointer;
    background: #ffffff; box-shadow: 0 1px 3px rgba(15,23,42,0.05), 0 0 0 1px rgba(15,23,42,0.06);
  }
  .row-top { display: flex; align-items: center; gap: 6px; margin-bottom: 4px; }
  .src-pill { padding: 1px 7px; border-radius: 4px; font-size: 11px; font-weight: 600; }
  .pri { padding: 1px 5px; border-radius: 4px; font-size: 10.5px; font-weight: 600; background: #fef3c7; color: #b45309; }
  .pri.urgent { background: #fee2e2; color: #b91c1c; }
  .row-time { margin-left: auto; font-size: 11px; color: #64748b; }
  .row-title { font-size: 13px; font-weight: 600; color: #0f172a; }
  .row-body {
    font-size: 12px; color: #334155; line-height: 1.45; margin-top: 3px;
    display: -webkit-box; line-clamp: 2; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
  }
  .row-actions { display: flex; justify-content: flex-end; gap: 5px; margin-top: 7px; }
  .row-actions button {
    border: none; border-radius: 5px; padding: 3px 8px;
    background: #f1f5f9; color: #334155; font: inherit; font-size: 11px; font-weight: 500; cursor: pointer;
  }
  .row-actions button:hover { background: #e2e8f0; }
  .row-actions button.trash:hover { background: #fee2e2; color: #b91c1c; }
  .dnd-note { margin: auto; font-size: 12px; color: #64748b; }
  .footer {
    height: 34px; border: none; border-top: 1px solid rgba(15,23,42,0.075);
    background: #ffffff; color: #2b59c3; font-size: 12px; font-weight: 600; cursor: pointer;
  }
  .footer:hover { background: #f8fafc; }
</style>
