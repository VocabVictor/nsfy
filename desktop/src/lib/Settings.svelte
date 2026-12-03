<script lang="ts">
  import { invoke } from '@tauri-apps/api/core';
  import {
    servers, topics, addServer, removeServer, setServerToken,
    advancedPreferences, dndAllowedPriorities, doNotDisturb, layoutMode, notificationMode,
    popupPosition, windowBehavior,
    savePreferences, type LayoutMode, type NotificationMode, type PopupPosition, type WindowBehavior,
    type AdvancedPreferences,
  } from './stores/nsfy';
  import AdvancedSettings from './AdvancedSettings.svelte';
  import NotificationSettings from './NotificationSettings.svelte';

  let { onsaved }: { onsaved?: () => void } = $props();

  type Tab = 'notify' | 'servers' | 'system' | 'network';
  let tab = $state<Tab>('notify');

  let newUrl = $state('');
  let newName = $state('');
  let newToken = $state('');
  let showAdd = $state(false);
  let addError = $state('');
  let editTokenUrl = $state<string | null>(null);
  let editTokenValue = $state('');
  let draftLayout = $state<LayoutMode>('split');
  let draftWindow = $state<WindowBehavior>('resident');
  let draftDnd = $state(false);
  let draftDndPriorities = $state<number[]>([]);
  let draftNotificationMode = $state<NotificationMode>('system');
  let draftPosition = $state<PopupPosition>('top-right');
  let dirty = $state(false);
  let saveError = $state('');
  let draftAdvanced = $state<AdvancedPreferences>({ ...$advancedPreferences });

  $effect(() => {
    if (dirty) return;
    draftLayout = $layoutMode;
    draftWindow = $windowBehavior;
    draftDnd = $doNotDisturb;
    draftDndPriorities = [...$dndAllowedPriorities];
    draftNotificationMode = $notificationMode;
    draftPosition = $popupPosition;
    draftAdvanced = { ...$advancedPreferences, topicRules: { ...$advancedPreferences.topicRules } };
  });

  function changed() { dirty = true; }

  async function saveSettings() {
    saveError = '';
    try {
      await invoke('apply_desktop_settings', {
        autoStart: draftAdvanced.autoStart,
        startMinimized: draftAdvanced.startMinimized,
        dndShortcut: draftAdvanced.dndShortcut,
        showShortcut: draftAdvanced.showShortcut,
      });
    } catch (error) {
      saveError = String(error);
      return;
    }
    savePreferences({
      layoutMode: draftLayout, windowBehavior: draftWindow,
      doNotDisturb: draftDnd, notificationMode: draftNotificationMode,
      dndAllowedPriorities: draftDndPriorities,
      popupPosition: draftPosition,
      advanced: draftAdvanced,
    });
    dirty = false;
    onsaved?.();
  }

  function focusOnMount(el: HTMLElement) { el.focus(); }

  function submitAdd() {
    if (!newUrl || !newName) return;
    try {
      addServer(newUrl, newName, newToken.trim());
      newUrl = ''; newName = ''; newToken = ''; addError = ''; showAdd = false;
    } catch (error) {
      addError = error instanceof Error ? error.message : '服务器地址无效，请包含 http:// 或 https://';
    }
  }

  function openTokenEditor(url: string, current: string | undefined) {
    editTokenUrl = url;
    editTokenValue = current || '';
  }

  function saveToken() {
    if (editTokenUrl === null) return;
    setServerToken(editTokenUrl, editTokenValue.trim());
    editTokenUrl = null;
    editTokenValue = '';
  }

  function confirmRemove(url: string, name: string) {
    const count = $topics.filter(t => t.server === url).length;
    const extra = count > 0 ? `及其 ${count} 个已订阅频道` : '';
    if (confirm(`移除服务器“${name}”${extra}？此操作不可撤销。`)) removeServer(url);
  }
</script>

<!-- Unified Inset White Sheet — zero nested cards, zero pastel icon boxes -->
<main class="workspace-sheet">
  <header class="sheet-head">
    <div class="head-left">
      <h1>设置</h1>
      <div class="seg-track" role="tablist" aria-label="设置分类">
        <button type="button" role="tab" aria-selected={tab === 'notify'} class="seg-btn" class:active={tab === 'notify'} onclick={() => tab = 'notify'}>通知与勿扰</button>
        <button type="button" role="tab" aria-selected={tab === 'servers'} class="seg-btn" class:active={tab === 'servers'} onclick={() => tab = 'servers'}>
          服务器节点 <span class="seg-num">{$servers.length}</span>
        </button>
        <button type="button" role="tab" aria-selected={tab === 'system'} class="seg-btn" class:active={tab === 'system'} onclick={() => tab = 'system'}>系统与规则</button>
        <button type="button" role="tab" aria-selected={tab === 'network'} class="seg-btn" class:active={tab === 'network'} onclick={() => tab = 'network'}>连接与备份</button>
      </div>
    </div>

    <div class="head-right" aria-live="polite">
      {#if saveError}<span class="err-msg">{saveError}</span>{/if}
      {#if dirty}<span class="unsaved-tip">未保存</span>{/if}
      <button type="button" class="btn-primary" disabled={!dirty} onclick={saveSettings}>保存更改</button>
    </div>
  </header>

  <div class="sheet-scroll">
    <div class="settings-column">
      {#if tab === 'notify'}
        <NotificationSettings
          bind:windowBehavior={draftWindow} bind:doNotDisturb={draftDnd}
          bind:dndAllowedPriorities={draftDndPriorities}
          bind:notificationMode={draftNotificationMode} bind:popupPosition={draftPosition}
          onchange={changed}
        />
      {:else if tab === 'servers'}
        <section class="settings-section">
          <div class="sec-head">
            <h2>推送服务器节点</h2>
            <button type="button" class="btn-outline" onclick={() => showAdd = !showAdd}>
              {showAdd ? '收起' : '+ 添加服务器'}
            </button>
          </div>

          {#if showAdd}
            <!-- svelte-ignore a11y_no_static_element_interactions -->
            <div class="add-box" onkeydown={(e) => {
              if (e.key === 'Escape') showAdd = false;
              if (e.key === 'Enter') submitAdd();
            }}>
              <input aria-label="节点名称" type="text" name="serverName" autocomplete="off" placeholder="名称，如 Tencent VPS…" bind:value={newName} use:focusOnMount />
              <input aria-label="服务器地址" type="url" name="serverUrl" autocomplete="off" spellcheck="false" placeholder="https://push.example.com…" bind:value={newUrl} />
              <input aria-label="访问令牌" type="password" name="serverToken" autocomplete="off" placeholder="访问令牌（可选）…" bind:value={newToken} />
              <button type="button" class="btn-primary" disabled={!newUrl || !newName} onclick={submitAdd}>添加</button>
              {#if addError}<div class="err-msg full">{addError}</div>{/if}
            </div>
          {/if}

          {#each $servers as s (s.url)}
            <div class="srv-row">
              <div class="srv-main">
                <div class="srv-top">
                  <span class="srv-name">{s.name}</span>
                  <span class="srv-state" class:authed={Boolean(s.token)}>
                    {s.token ? 'Bearer 鉴权' : '免鉴权'}
                  </span>
                </div>
                <div class="srv-url"><span translate="no">{s.url}</span> · {$topics.filter(t => t.server === s.url).length} 个频道</div>

                {#if editTokenUrl === s.url}
                  <!-- svelte-ignore a11y_no_static_element_interactions -->
                  <div class="token-bar" onkeydown={(e) => {
                    if (e.key === 'Escape') editTokenUrl = null;
                    if (e.key === 'Enter') saveToken();
                  }}>
                    <input aria-label="访问令牌" type="password" autocomplete="off" placeholder="输入新的 Bearer 令牌（留空清除）…" bind:value={editTokenValue} use:focusOnMount />
                    <button type="button" class="btn-primary" onclick={saveToken}>保存令牌</button>
                  </div>
                {/if}
              </div>

              <div class="srv-actions">
                <button type="button" class="btn-outline" onclick={() => openTokenEditor(s.url, s.token)}>修改令牌</button>
                <button type="button" class="btn-outline danger" onclick={() => confirmRemove(s.url, s.name)}>移除</button>
              </div>
            </div>
          {/each}
        </section>

        <section class="settings-section">
          <h2>默认启动视图</h2>
          <div class="kv-row">
            <div class="kv-copy">
              <div class="kv-title">启动时打开</div>
              <div class="kv-desc">全部消息汇聚时间线，或直接进入上次浏览的频道</div>
            </div>
            <div class="seg-track" role="radiogroup" aria-label="启动视图">
              <button type="button" role="radio" aria-checked={draftLayout === 'timeline'} class="seg-btn" class:active={draftLayout === 'timeline'} onclick={() => { draftLayout = 'timeline'; changed(); }}>全部消息</button>
              <button type="button" role="radio" aria-checked={draftLayout === 'split'} class="seg-btn" class:active={draftLayout === 'split'} onclick={() => { draftLayout = 'split'; changed(); }}>上次频道</button>
            </div>
          </div>
        </section>
      {:else if tab === 'system'}
        <AdvancedSettings bind:advanced={draftAdvanced} mode="system" onchange={changed} />
      {:else}
        <AdvancedSettings bind:advanced={draftAdvanced} mode="backup" onchange={changed} />
      {/if}
    </div>
  </div>
</main>

<style>
  .sheet-head { height: 52px; padding: 0 24px; border-bottom: 1px solid var(--line); display: flex; align-items: center; justify-content: space-between; gap: 16px; flex-shrink: 0; }
  .head-left { display: flex; align-items: center; gap: 18px; }
  .head-left h1 { font-size: 16px; font-weight: 600; color: var(--ink-1); }
  .head-right { display: flex; align-items: center; gap: 10px; }
  .unsaved-tip { font-size: 12px; color: var(--accent); font-weight: 500; }
  .err-msg { font-size: 12px; color: var(--danger-ink); }
  .err-msg.full { grid-column: 1 / -1; }
  .sheet-scroll { flex: 1; min-height: 0; overflow-y: auto; overscroll-behavior: contain; padding: 12px 28px 32px; }
  .settings-column { max-width: 760px; }
  .settings-section { padding: 20px 0 8px; border-bottom: 1px solid var(--line); }
  .settings-section:first-child { padding-top: 8px; }
  .settings-section:last-child { border-bottom: none; }
  .sec-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 6px; }
  h2 { font-size: 13.5px; font-weight: 600; color: var(--ink-1); margin-bottom: 6px; }
  .sec-head h2 { margin-bottom: 0; }
  .add-box { display: grid; grid-template-columns: 1fr 1.4fr 1fr auto; gap: 8px; padding: 12px 0; }
  .add-box input, .token-bar input { height: 30px; padding: 0 10px; border-radius: var(--r-xs); border: 1px solid var(--line-strong); background: var(--bg-sheet); color: var(--ink-1); font: inherit; font-size: 12.5px; }
  .srv-row, .kv-row { display: flex; align-items: center; justify-content: space-between; gap: 16px; padding: 12px 0; border-top: 1px solid var(--line-row); }
  .srv-main { flex: 1; min-width: 0; }
  .srv-top { display: flex; align-items: center; gap: 8px; }
  .srv-name { font-size: 13.5px; font-weight: 600; color: var(--ink-1); }
  .srv-state { font-size: 11.5px; color: var(--ink-3); }
  .srv-state.authed { color: var(--accent); font-weight: 500; }
  .srv-url { font-family: var(--font-mono); font-size: 12px; color: var(--ink-3); margin-top: 2px; }
  .token-bar { display: flex; gap: 8px; margin-top: 8px; max-width: 420px; }
  .token-bar input { flex: 1; }
  .srv-actions { display: flex; gap: 6px; flex-shrink: 0; }
  .btn-outline.danger { color: var(--danger-ink); }
  .btn-outline.danger:hover { background: var(--danger-soft); }
  .kv-copy { display: flex; flex-direction: column; gap: 2px; }
  .kv-title { font-size: 13px; font-weight: 500; color: var(--ink-1); }
  .kv-desc { font-size: 12px; color: var(--ink-3); }
</style>
