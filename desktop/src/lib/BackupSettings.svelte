<script lang="ts">
  import { invoke } from '@tauri-apps/api/core';
  import { topics, type AdvancedPreferences } from './stores/nsfy';

  let {
    advanced = $bindable(),
    onchange,
  }: {
    advanced: AdvancedPreferences;
    onchange: () => void;
  } = $props();

  let backupText = $state('');
  let includeTokens = $state(false);
  let backupStatus = $state('');

  function update(patch: Partial<AdvancedPreferences>) {
    advanced = { ...advanced, ...patch };
    onchange();
  }

  async function exportBackup() {
    backupText = await invoke<string>('export_config', { includeTokens });
    await navigator.clipboard.writeText(backupText).catch(() => {});
    backupStatus = '配置已复制至剪贴板';
  }

  async function importBackup() {
    try {
      await invoke('import_config', { content: backupText });
      backupStatus = '导入成功，正在重载…';
      location.reload();
    } catch (error) {
      backupStatus = String(error);
    }
  }

  async function resetSettings() {
    if (!confirm('恢复默认设置？已配置的服务器和订阅频道将保留。')) return;
    await invoke('reset_preferences');
    location.reload();
  }
</script>

<section class="settings-section">
  <div class="sec-head">
    <h2>网络代理与长连接状态</h2>
    <button type="button" class="btn-outline" onclick={() => location.reload()}>立即重连</button>
  </div>

  <div class="kv-row">
    <div class="kv-copy">
      <div class="kv-title">代理策略</div>
      <div class="kv-desc">切换并保存设置后生效</div>
    </div>
    <div class="seg-track" role="radiogroup" aria-label="代理策略">
      <button type="button" role="radio" aria-checked={advanced.proxyMode === 'system'} class="seg-btn" class:active={advanced.proxyMode === 'system'} onclick={() => update({ proxyMode: 'system' })}>跟随系统代理</button>
      <button type="button" role="radio" aria-checked={advanced.proxyMode === 'direct'} class="seg-btn" class:active={advanced.proxyMode === 'direct'} onclick={() => update({ proxyMode: 'direct' })}>直连服务器</button>
    </div>
  </div>

  {#each $topics as topic (`${topic.server}/${topic.name}`)}
    <div class="kv-row">
      <div class="kv-title" translate="no"># {topic.name}</div>
      <div class="conn-right">
        {#if topic.lastConnectedAt}
          <span class="conn-time">最近握手 {new Intl.DateTimeFormat('zh-CN', { hour: '2-digit', minute: '2-digit', second: '2-digit' }).format(new Date(topic.lastConnectedAt))}</span>
        {/if}
        <span class="conn-state" class:on={topic.connected}>
          <span class="dot"></span>{topic.connected ? '运行中' : '未连接'}
        </span>
      </div>
    </div>
  {/each}
</section>

<section class="settings-section">
  <h2>配置导出与恢复</h2>

  <div class="kv-row">
    <label class="inline-sw">
      <span class="mac-switch">
        <input type="checkbox" bind:checked={includeTokens} />
        <span class="slider"></span>
      </span>
      <span class="kv-title">导出 JSON 时包含服务器访问令牌</span>
    </label>
    <button type="button" class="btn-outline" onclick={exportBackup}>导出并复制</button>
  </div>

  <textarea aria-label="配置 JSON" spellcheck="false" bind:value={backupText} placeholder="导出的 JSON 配置会显示在这里，也可直接粘贴配置后点击导入…"></textarea>

  <div class="backup-foot" aria-live="polite">
    {#if backupStatus}<span class="status-note">{backupStatus}</span>{/if}
    <div class="ml-auto inline-inputs">
      <button type="button" class="btn-outline" disabled={!backupText.trim()} onclick={importBackup}>导入配置</button>
      <button type="button" class="btn-outline danger" onclick={resetSettings}>恢复默认设置</button>
    </div>
  </div>
</section>

<style>
  .settings-section { padding: 20px 0 8px; border-bottom: 1px solid var(--line); }
  .settings-section:first-child { padding-top: 8px; }
  .settings-section:last-child { border-bottom: none; }
  .sec-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 6px; }
  h2 { font-size: 13.5px; font-weight: 600; color: var(--ink-1); margin-bottom: 6px; }
  .sec-head h2 { margin-bottom: 0; }
  .kv-row { display: flex; align-items: center; justify-content: space-between; gap: 20px; padding: 12px 0; border-top: 1px solid var(--line-row); }
  .kv-row:first-of-type { border-top: none; }
  .kv-copy { display: flex; flex-direction: column; gap: 2px; }
  .kv-title { font-size: 13px; font-weight: 500; color: var(--ink-1); }
  .kv-desc { font-size: 12px; color: var(--ink-3); }
  .inline-sw, .inline-inputs { display: inline-flex; align-items: center; gap: 8px; cursor: pointer; }
  textarea { width: 100%; height: 96px; padding: 10px 12px; margin-top: 8px; border-radius: var(--r-sm); border: 1px solid var(--line-strong); background: var(--bg-sheet); font-family: var(--font-mono); font-size: 12px; resize: vertical; }
  .conn-right { display: flex; align-items: center; gap: 10px; }
  .conn-time { font-size: 12px; color: var(--ink-3); }
  .conn-state { display: inline-flex; align-items: center; gap: 5px; font-size: 12px; font-weight: 500; color: var(--ink-3); }
  .conn-state.on { color: var(--ok-ink); }
  .conn-state .dot { width: 6px; height: 6px; border-radius: 50%; background: currentColor; }
  .backup-foot { display: flex; align-items: center; gap: 10px; margin-top: 10px; }
  .ml-auto { margin-left: auto; }
  .status-note { font-size: 12px; color: var(--ok-ink); }
  .danger { color: var(--danger-ink); }
</style>
