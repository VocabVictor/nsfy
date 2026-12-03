<script lang="ts">
  import {
    type NotificationMode, type PopupPosition, type WindowBehavior,
  } from './stores/nsfy';

  let {
    windowBehavior = $bindable(), doNotDisturb = $bindable(),
    dndAllowedPriorities = $bindable(),
    notificationMode = $bindable(), popupPosition = $bindable(), onchange,
  }: {
    windowBehavior: WindowBehavior;
    doNotDisturb: boolean;
    dndAllowedPriorities: number[];
    notificationMode: NotificationMode;
    popupPosition: PopupPosition;
    onchange: () => void;
  } = $props();

  const positions: { value: PopupPosition; label: string }[] = [
    { value: 'top-left', label: '左上' },
    { value: 'top-right', label: '右上' },
    { value: 'bottom-left', label: '左下' },
    { value: 'bottom-right', label: '右下' },
    { value: 'center', label: '居中' },
  ];
  const modes: { value: NotificationMode; label: string; detail: string }[] = [
    { value: 'silent', label: '静默收件', detail: '仅进入消息列表，不打断当前工作' },
    { value: 'system', label: '系统通知', detail: '投递至操作系统原生通知中心' },
    { value: 'temporary', label: '桌面横幅', detail: '轻量弹出数秒后自动收起' },
    { value: 'persistent', label: '常驻提醒', detail: '需手动确认或关闭后才消失' },
  ];
  const priorities = [
    { value: 5, label: '紧急' }, { value: 4, label: '高优' },
    { value: 3, label: '普通' }, { value: 2, label: '低' },
    { value: 1, label: '最低' },
  ];

  function toggleDndPriority(value: number) {
    dndAllowedPriorities = dndAllowedPriorities.includes(value)
      ? dndAllowedPriorities.filter(item => item !== value)
      : [...dndAllowedPriorities, value].sort((a, b) => b - a);
    onchange();
  }
</script>

<section class="settings-section">
  <h2>提醒与横幅</h2>

  <div class="kv-row">
    <div class="kv-copy">
      <div class="kv-title">主窗口行为</div>
      <div class="kv-desc">后台驻留托盘不抢占焦点，或收到消息时拉起主窗口</div>
    </div>
    <div class="seg-track" role="radiogroup" aria-label="主窗口行为">
      <button type="button" role="radio" aria-checked={windowBehavior === 'resident'} class="seg-btn" class:active={windowBehavior === 'resident'} onclick={() => { windowBehavior = 'resident'; onchange(); }}>
        驻留托盘
      </button>
      <button type="button" role="radio" aria-checked={windowBehavior === 'popup'} class="seg-btn" class:active={windowBehavior === 'popup'} onclick={() => { windowBehavior = 'popup'; onchange(); }}>
        消息时弹出
      </button>
    </div>
  </div>

  <div class="kv-block">
    <div class="kv-title">通知呈现方式</div>
    <div class="mode-list" role="radiogroup" aria-label="通知呈现方式">
      {#each modes as m}
        <button
          type="button"
          role="radio"
          aria-checked={notificationMode === m.value}
          class="mode-option"
          class:active={notificationMode === m.value}
          onclick={() => { notificationMode = m.value; onchange(); }}
        >
          <span class="radio-dot"></span>
          <span class="m-copy">
            <span class="m-name">{m.label}</span>
            <span class="m-desc">{m.detail}</span>
          </span>
        </button>
      {/each}
    </div>
  </div>

  {#if notificationMode === 'temporary' || notificationMode === 'persistent'}
    <div class="kv-row">
      <div class="kv-copy">
        <div class="kv-title">横幅屏幕位置</div>
        <div class="kv-desc">选择桌面提醒卡片停靠位置</div>
      </div>
      <div class="seg-track" role="radiogroup" aria-label="横幅屏幕位置">
        {#each positions as pos}
          <button type="button" role="radio" aria-checked={popupPosition === pos.value} class="seg-btn" class:active={popupPosition === pos.value} onclick={() => { popupPosition = pos.value; onchange(); }}>
            {pos.label}
          </button>
        {/each}
      </div>
    </div>
  {/if}
</section>

<section class="settings-section">
  <h2>勿扰模式</h2>

  <label class="kv-row interactive">
    <span class="kv-copy">
      <span class="kv-title">开启勿扰模式</span>
      <span class="kv-desc">勿扰期间正常接收并归档消息，仅静音横幅与提示音（快捷键 D）</span>
    </span>
    <span class="mac-switch">
      <input type="checkbox" checked={doNotDisturb} onchange={(e) => { doNotDisturb = e.currentTarget.checked; onchange(); }} />
      <span class="slider"></span>
    </span>
  </label>

  <div class="kv-row">
    <div class="kv-copy">
      <div class="kv-title">允许穿透勿扰的优先级</div>
      <div class="kv-desc">仅对发送方开启“弹出通知”的消息生效</div>
    </div>
    <div class="pri-pills">
      {#each priorities as p}
        <button
          type="button"
          class="pri-chip"
          class:active={dndAllowedPriorities.includes(p.value)}
          onclick={() => toggleDndPriority(p.value)}
        >
          {p.label}
        </button>
      {/each}
    </div>
  </div>
</section>

<style>
  .settings-section {
    padding: 24px 0 8px;
    border-bottom: 1px solid var(--line);
  }
  .settings-section:first-child { padding-top: 8px; }
  .settings-section:last-child { border-bottom: none; }

  h2 {
    font-size: 13.5px;
    font-weight: 600;
    color: var(--ink-1);
    margin-bottom: 6px;
  }

  .kv-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 20px;
    padding: 13px 0;
    border-top: 1px solid var(--line-row);
  }
  .kv-row:first-of-type { border-top: none; }
  .kv-row.interactive { cursor: pointer; }

  .kv-block {
    padding: 13px 0;
    border-top: 1px solid var(--line-row);
    display: flex;
    flex-direction: column;
    gap: 10px;
  }

  .kv-copy { display: flex; flex-direction: column; gap: 2px; }
  .kv-title { font-size: 13px; font-weight: 500; color: var(--ink-1); }
  .kv-desc { font-size: 12px; color: var(--ink-3); }

  .mode-list {
    display: grid;
    grid-template-columns: repeat(2, 1fr);
    gap: 8px;
  }
  .mode-option {
    padding: 11px 13px;
    border-radius: var(--r-sm);
    border: 1px solid var(--line);
    background: var(--bg-sheet);
    font: inherit;
    text-align: left;
    cursor: pointer;
    display: flex;
    align-items: flex-start;
    gap: 10px;
    transition: border-color 140ms ease, background-color 140ms ease;
  }
  .mode-option:hover { border-color: var(--line-strong); background: var(--bg-hover); }
  .mode-option.active {
    border-color: var(--accent);
    background: var(--accent-soft);
  }
  .radio-dot {
    margin-top: 2px;
    width: 14px; height: 14px; border-radius: 50%;
    border: 1.5px solid var(--line-strong);
    background: var(--bg-sheet);
    flex-shrink: 0;
  }
  .mode-option.active .radio-dot {
    border-color: var(--accent);
    border-width: 4.5px;
  }
  .m-copy { display: flex; flex-direction: column; gap: 2px; }
  .m-name { font-size: 13px; font-weight: 600; color: var(--ink-1); }
  .mode-option.active .m-name { color: var(--accent); }
  .m-desc { font-size: 12px; color: var(--ink-3); }

  .pri-pills { display: flex; gap: 6px; flex-wrap: wrap; }
  .pri-chip {
    height: 28px; padding: 0 11px;
    border-radius: 6px; border: 1px solid var(--line-strong);
    background: var(--bg-sheet); color: var(--ink-2);
    font: inherit; font-size: 12px; font-weight: 500;
    cursor: pointer;
    transition: background-color 120ms ease, border-color 120ms ease, color 120ms ease;
  }
  .pri-chip:hover { background: var(--bg-hover); color: var(--ink-1); }
  .pri-chip.active {
    border-color: var(--accent);
    background: var(--accent-soft);
    color: var(--accent);
    font-weight: 600;
  }
</style>
