<script lang="ts">
  import { servers, topics } from './stores/nsfy';
  import { postMessage } from './post-json';
  import PublishTargetPicker from './PublishTargetPicker.svelte';
  import NodeStatusCard from './NodeStatusCard.svelte';

  let {
    docked = false,
    onclose,
    initialServer,
    initialTopic,
  }: {
    docked?: boolean;
    onclose?: () => void;
    initialServer?: string;
    initialTopic?: string;
  } = $props();

  let serverUrl = $state('');
  let topicName = $state('');
  let titleAndCat = $state('');
  let message = $state('');
  let priority = $state(3);
  let popup = $state(true);
  let bypassDnd = $state(false);
  let status = $state<'idle' | 'sending' | 'sent' | 'error'>('idle');
  let statusMsg = $state('');

  const PRIORITIES = [
    { value: 5, label: '紧急' },
    { value: 4, label: '高优' },
    { value: 3, label: '普通' },
    { value: 1, label: '低优' },
  ];

  $effect(() => {
    if (initialServer) serverUrl = initialServer;
    else if (!serverUrl && $servers[0]) serverUrl = $servers[0].url;
  });

  $effect(() => {
    if (initialTopic) topicName = initialTopic;
    else if (!topicName && $topics[0]) topicName = $topics[0].name;
  });

  function parseTitleAndCategory(raw: string): { title: string; category: string[] } {
    const trimmed = raw.trim();
    if (!trimmed) return { title: '', category: [] };
    if (trimmed.includes('::')) {
      const [catPart, ...rest] = trimmed.split('::');
      return {
        category: catPart.split('/').map(s => s.trim()).filter(Boolean),
        title: rest.join('::').trim(),
      };
    }
    return { title: trimmed, category: [] };
  }

  async function doPublish() {
    if (!message.trim() || !serverUrl || status === 'sending') return;
    status = 'sending';
    statusMsg = '正在推送…';
    const parsed = parseTitleAndCategory(titleAndCat);
    const targetTopic = topicName.trim() || 'default';
    try {
      await postMessage(serverUrl, targetTopic, {
        title: parsed.title,
        message: message.trim(),
        priority,
        tags: [],
        category: parsed.category,
        popup,
        bypassDnd,
      });
      status = 'sent';
      statusMsg = `已推送至 #${targetTopic}`;
      message = '';
      titleAndCat = '';
      setTimeout(() => {
        status = 'idle';
        statusMsg = '';
        if (!docked) onclose?.();
      }, 1000);
    } catch {
      status = 'error';
      statusMsg = '推送失败，请检查服务器或令牌';
    }
  }

  function onFormKeydown(event: KeyboardEvent) {
    if ((event.ctrlKey || event.metaKey) && event.key === 'Enter') {
      event.preventDefault();
      void doPublish();
    } else if (event.key === 'Escape' && !docked) {
      onclose?.();
    }
  }
</script>

<svelte:window onkeydown={onFormKeydown} />

{#snippet studioContent()}
  <aside class="studio-panel" class:is-drawer={!docked} aria-label="快速发布与节点状态">
    <div class="studio-head">
      <span>快速发布消息</span>
      {#if docked}
        <span class="shortcut-tip">Ctrl + Enter</span>
      {:else if onclose}
        <button type="button" class="close-x" aria-label="关闭发布面板" onclick={onclose}>×</button>
      {/if}
    </div>

    <PublishTargetPicker bind:serverUrl bind:topicName />

    <label class="field">
      <span class="field-lbl">消息标题（可选，支持 分类/子类::标题）</span>
      <input
        type="text"
        class="inset-input"
        autocomplete="off"
        placeholder="一句话概括事件或 运维/数据库::标题…"
        bind:value={titleAndCat}
      />
    </label>

    <label class="field">
      <span class="field-lbl">推送正文（支持 Markdown 与代码块）</span>
      <textarea
        id="nsfy-quick-publish-body"
        class="inset-textarea"
        rows="4"
        placeholder="输入推送正文、告警详情或排障代码块…"
        bind:value={message}
      ></textarea>
    </label>

    <div class="field">
      <span class="field-lbl">优先级</span>
      <div class="pri-grid" role="radiogroup" aria-label="优先级">
        {#each PRIORITIES as p}
          <button
            type="button"
            role="radio"
            aria-checked={priority === p.value}
            class="pri-opt"
            class:on={priority === p.value}
            onclick={() => priority = p.value}
          >
            {p.label}
          </button>
        {/each}
      </div>
    </div>

    <label class="toggle-row">
      <span>要求接收端弹出横幅</span>
      <span class="mac-switch">
        <input
          type="checkbox"
          checked={popup}
          onchange={(e) => { popup = e.currentTarget.checked; if (!popup) bypassDnd = false; }}
        />
        <span class="slider"></span>
      </span>
    </label>

    <label class="toggle-row">
      <span class:muted={!popup}>穿透接收端勿扰时段</span>
      <span class="mac-switch">
        <input type="checkbox" bind:checked={bypassDnd} disabled={!popup} />
        <span class="slider"></span>
      </span>
    </label>

    <button
      type="button"
      class="send-cta"
      disabled={!message.trim() || !serverUrl || status === 'sending'}
      onclick={doPublish}
    >
      {status === 'sending' ? '正在推送…' : `立即推送至 #${topicName.trim() || 'default'}`}
    </button>

    {#if statusMsg}
      <div class="pub-feedback" class:err={status === 'error'} aria-live="polite">{statusMsg}</div>
    {/if}

    <NodeStatusCard />
  </aside>
{/snippet}

{#if docked}
  {@render studioContent()}
{:else}
  <!-- svelte-ignore a11y_no_static_element_interactions -->
  <div
    class="drawer-backdrop"
    onclick={(e) => { if (e.target === e.currentTarget) onclose?.(); }}
    onkeydown={(e) => { if (e.key === 'Escape') onclose?.(); }}
  >
    {@render studioContent()}
  </div>
{/if}

<style>
  .studio-panel {
    width: 306px; flex-shrink: 0; background: var(--bg-list);
    border-left: 1px solid var(--line);
    padding: 15px 16px; display: flex; flex-direction: column; gap: 12px;
    overflow-y: auto; overscroll-behavior: contain;
  }
  .studio-panel.is-drawer {
    height: 100%; width: 340px; border-left: none; box-shadow: var(--shadow-drawer);
  }
  .studio-head {
    display: flex; align-items: center; justify-content: space-between;
    font-size: 14px; font-weight: 600; color: var(--ink-1);
  }
  .shortcut-tip { font-size: 11px; font-weight: 400; color: var(--ink-3); }
  .close-x {
    width: 26px; height: 26px; border: none; border-radius: 6px;
    background: var(--bg-inset); color: var(--ink-2); font-size: 16px; cursor: pointer;
  }
  .field { display: flex; flex-direction: column; gap: 5px; }
  .field-lbl { font-size: 11.5px; font-weight: 500; color: var(--ink-3); }
  .inset-input {
    height: 33px; padding: 0 10px; border-radius: var(--r-sm); border: none;
    background: var(--bg-inset); color: var(--ink-1); font-size: 12.5px;
  }
  .inset-textarea {
    min-height: 88px; max-height: 180px; resize: vertical;
    padding: 9px 11px; border-radius: var(--r-sm); border: none;
    background: var(--bg-inset); color: var(--ink-1); font-size: 12.5px; line-height: 1.5;
  }
  .inset-input::placeholder, .inset-textarea::placeholder { color: var(--ink-4); }
  .inset-input:focus-visible, .inset-textarea:focus-visible {
    outline: none; background: #fff; box-shadow: 0 0 0 1.5px var(--accent);
  }
  .pri-grid {
    display: grid; grid-template-columns: repeat(4, 1fr); gap: 4px;
    padding: 3px; border-radius: var(--r-sm); background: var(--bg-inset);
  }
  .pri-opt {
    height: 26px; border: none; border-radius: 6px; background: transparent;
    color: var(--ink-2); font-size: 12px; cursor: pointer;
  }
  .pri-opt.on {
    background: var(--bg-sheet); color: var(--accent); font-weight: 600;
    box-shadow: 0 1px 2px rgba(15, 23, 42, 0.08);
  }
  .toggle-row {
    display: flex; align-items: center; justify-content: space-between;
    font-size: 12.5px; color: var(--ink-2); cursor: pointer; padding: 1px 0;
  }
  .toggle-row .muted { color: var(--ink-4); }
  .send-cta {
    height: 36px; border: none; border-radius: 9px;
    background: var(--accent); color: #fff; font-size: 13px; font-weight: 600;
    cursor: pointer; box-shadow: 0 2px 6px rgba(43, 89, 195, 0.24);
    transition: background-color 150ms ease, transform 130ms var(--ease-out), opacity 150ms ease;
  }
  .send-cta:hover:not(:disabled) { background: var(--accent-hover); }
  .send-cta:active:not(:disabled) { transform: scale(0.98); }
  .send-cta:disabled { opacity: 0.48; box-shadow: none; cursor: default; }
  .pub-feedback { font-size: 12px; color: var(--ok); text-align: center; font-weight: 500; }
  .pub-feedback.err { color: var(--danger); }
  @media (max-width: 1080px) {
    .studio-panel:not(.is-drawer) { display: none; }
  }
</style>
