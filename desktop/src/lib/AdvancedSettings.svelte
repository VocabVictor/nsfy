<script lang="ts">
  import BackupSettings from './BackupSettings.svelte';
  import { clearAllMessages, topics, topicRuleKey, type AdvancedPreferences } from './stores/nsfy';

  let {
    advanced = $bindable(),
    mode = 'system',
    onchange,
  }: {
    advanced: AdvancedPreferences;
    mode?: 'system' | 'backup';
    onchange: () => void;
  } = $props();

  const days = [
    { value: 1, label: '一' }, { value: 2, label: '二' }, { value: 3, label: '三' },
    { value: 4, label: '四' }, { value: 5, label: '五' }, { value: 6, label: '六' },
    { value: 7, label: '日' },
  ];

  function update(patch: Partial<AdvancedPreferences>) {
    advanced = { ...advanced, ...patch };
    onchange();
  }

  function toggleDay(day: number) {
    update({
      dndDays: advanced.dndDays.includes(day)
        ? advanced.dndDays.filter(value => value !== day)
        : [...advanced.dndDays, day].sort(),
    });
  }

  function updateTopicRule(server: string, topic: string, field: 'mode' | 'bypassDnd', value: string | boolean) {
    const key = topicRuleKey(server, topic);
    const current = advanced.topicRules[key] || { mode: 'normal', bypassDnd: false };
    update({ topicRules: { ...advanced.topicRules, [key]: { ...current, [field]: value } } });
  }
</script>

{#if mode === 'system'}
  <section class="settings-section">
    <h2>开机启动与定时勿扰</h2>

    <label class="kv-row interactive">
      <span class="kv-copy">
        <span class="kv-title">登录系统后自动启动</span>
        <span class="kv-desc">开机后自动在后台连接所有订阅频道</span>
      </span>
      <span class="mac-switch">
        <input type="checkbox" checked={advanced.autoStart} onchange={e => update({ autoStart: e.currentTarget.checked })} />
        <span class="slider"></span>
      </span>
    </label>

    <label class="kv-row interactive">
      <span class="kv-copy">
        <span class="kv-title" class:muted={!advanced.autoStart}>自启时静默驻留托盘</span>
        <span class="kv-desc">启动时不主动弹出主窗口</span>
      </span>
      <span class="mac-switch">
        <input type="checkbox" checked={advanced.startMinimized} disabled={!advanced.autoStart} onchange={e => update({ startMinimized: e.currentTarget.checked })} />
        <span class="slider"></span>
      </span>
    </label>

    <label class="kv-row interactive">
      <span class="kv-copy">
        <span class="kv-title">按日程自动进入勿扰</span>
        <span class="kv-desc">到达设定时间段自动静音普通推送</span>
      </span>
      <span class="mac-switch">
        <input type="checkbox" checked={advanced.dndScheduleEnabled} onchange={e => update({ dndScheduleEnabled: e.currentTarget.checked })} />
        <span class="slider"></span>
      </span>
    </label>

    {#if advanced.dndScheduleEnabled}
      <div class="kv-row">
        <div class="time-range">
          <input aria-label="勿扰开始时间" type="time" value={advanced.dndStart} onchange={e => update({ dndStart: e.currentTarget.value })} />
          <span>至</span>
          <input aria-label="勿扰结束时间" type="time" value={advanced.dndEnd} onchange={e => update({ dndEnd: e.currentTarget.value })} />
        </div>
        <div class="day-pills">
          {#each days as d}
            <button type="button" class="day-btn" class:active={advanced.dndDays.includes(d.value)} onclick={() => toggleDay(d.value)}>
              {d.label}
            </button>
          {/each}
        </div>
      </div>
    {/if}
  </section>

  <section class="settings-section">
    <h2>声音、隐私与热键</h2>

    <label class="kv-row interactive">
      <span class="kv-title">在系统通知中显示消息正文预览</span>
      <span class="mac-switch">
        <input type="checkbox" checked={advanced.showPreview} onchange={e => update({ showPreview: e.currentTarget.checked })} />
        <span class="slider"></span>
      </span>
    </label>

    <label class="kv-row interactive">
      <span class="kv-title">播放普通消息提示音</span>
      <span class="mac-switch">
        <input type="checkbox" checked={advanced.soundEnabled} onchange={e => update({ soundEnabled: e.currentTarget.checked })} />
        <span class="slider"></span>
      </span>
    </label>

    <label class="kv-row interactive">
      <span class="kv-title">紧急告警使用加强提示音</span>
      <span class="mac-switch">
        <input type="checkbox" checked={advanced.urgentSoundEnabled} onchange={e => update({ urgentSoundEnabled: e.currentTarget.checked })} />
        <span class="slider"></span>
      </span>
    </label>

    <div class="kv-row">
      <div class="kv-copy">
        <div class="kv-title">全局系统热键</div>
        <div class="kv-desc">示例：Ctrl+Alt+D，保存时校验冲突</div>
      </div>
      <div class="inline-inputs">
        <label>切换勿扰 <input class="mono-in" autocomplete="off" spellcheck="false" value={advanced.dndShortcut} onchange={e => update({ dndShortcut: e.currentTarget.value })} /></label>
        <label>唤起窗口 <input class="mono-in" autocomplete="off" spellcheck="false" value={advanced.showShortcut} onchange={e => update({ showShortcut: e.currentTarget.value })} /></label>
      </div>
    </div>

    <div class="kv-row">
      <div class="kv-copy">
        <div class="kv-title">本地历史保留天数</div>
        <div class="kv-desc">超期消息自动清理，不影响服务端</div>
      </div>
      <div class="inline-inputs">
        <label>收件箱 <input type="number" min="1" max="3650" value={advanced.retentionDays} onchange={e => update({ retentionDays: Math.max(1, Number(e.currentTarget.value)) })} /></label>
        <label>回收站 <input type="number" min="1" max="3650" value={advanced.trashRetentionDays} onchange={e => update({ trashRetentionDays: Math.max(1, Number(e.currentTarget.value)) })} /></label>
        <button type="button" class="btn-outline" onclick={() => { if (confirm('清空本机消息缓存至回收站？')) clearAllMessages(); }}>清空缓存</button>
      </div>
    </div>
  </section>

  {#if $topics.length}
    <section class="settings-section">
      <h2>频道独立通知规则</h2>
      {#each $topics as topic (`rule-${topic.server}/${topic.name}`)}
        {@const key = topicRuleKey(topic.server, topic.name)}
        {@const rule = advanced.topicRules[key] || { mode: 'normal', bypassDnd: false }}
        <div class="kv-row">
          <div class="kv-title" translate="no"># {topic.name}</div>
          <div class="rule-controls">
            <div class="seg-track" role="radiogroup" aria-label={`${topic.name} 提醒模式`}>
              <button type="button" role="radio" aria-checked={rule.mode === 'normal'} class="seg-btn" class:active={rule.mode === 'normal'} onclick={() => updateTopicRule(topic.server, topic.name, 'mode', 'normal')}>正常提醒</button>
              <button type="button" role="radio" aria-checked={rule.mode === 'high'} class="seg-btn" class:active={rule.mode === 'high'} onclick={() => updateTopicRule(topic.server, topic.name, 'mode', 'high')}>仅高优</button>
              <button type="button" role="radio" aria-checked={rule.mode === 'mute'} class="seg-btn" class:active={rule.mode === 'mute'} onclick={() => updateTopicRule(topic.server, topic.name, 'mode', 'mute')}>静音</button>
            </div>
            <label class="inline-sw">
              <span>穿透勿扰</span>
              <span class="mac-switch">
                <input type="checkbox" checked={rule.bypassDnd} onchange={e => updateTopicRule(topic.server, topic.name, 'bypassDnd', e.currentTarget.checked)} />
                <span class="slider"></span>
              </span>
            </label>
          </div>
        </div>
      {/each}
    </section>
  {/if}
{:else}
  <BackupSettings bind:advanced {onchange} />
{/if}

<style>
  .settings-section { padding: 20px 0 8px; border-bottom: 1px solid var(--line); }
  .settings-section:first-child { padding-top: 8px; }
  .settings-section:last-child { border-bottom: none; }
  h2 { font-size: 13.5px; font-weight: 600; color: var(--ink-1); margin-bottom: 6px; }
  .kv-row { display: flex; align-items: center; justify-content: space-between; gap: 20px; padding: 12px 0; border-top: 1px solid var(--line-row); }
  .kv-row:first-of-type { border-top: none; }
  .kv-row.interactive { cursor: pointer; }
  .kv-copy { display: flex; flex-direction: column; gap: 2px; }
  .kv-title { font-size: 13px; font-weight: 500; color: var(--ink-1); }
  .kv-title.muted { color: var(--ink-4); }
  .kv-desc { font-size: 12px; color: var(--ink-3); }
  .time-range, .inline-inputs, .rule-controls { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
  .inline-inputs label, .inline-sw { display: inline-flex; align-items: center; gap: 7px; font-size: 12px; color: var(--ink-2); cursor: pointer; }
  input[type="time"], input[type="number"], .mono-in { height: 30px; padding: 0 9px; border-radius: var(--r-xs); border: 1px solid var(--line-strong); background: var(--bg-sheet); color: var(--ink-1); font-size: 12.5px; }
  input[type="number"] { width: 76px; }
  .mono-in { width: 124px; font-family: var(--font-mono); font-size: 12px; }
  .day-pills { display: flex; gap: 5px; }
  .day-btn { width: 28px; height: 28px; border-radius: 6px; border: 1px solid var(--line-strong); background: var(--bg-sheet); color: var(--ink-2); font-size: 12px; cursor: pointer; }
  .day-btn.active { border-color: var(--accent); background: var(--accent-soft); color: var(--accent); font-weight: 600; }
</style>
