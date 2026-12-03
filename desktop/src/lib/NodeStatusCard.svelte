<script lang="ts">
  import { servers, topics, doNotDisturb, setDoNotDisturb } from './stores/nsfy';
</script>

<div class="nodes-box">
  <div class="nodes-head">连接节点与勿扰状态</div>
  {#each $servers as s (s.url)}
    {@const srvTopics = $topics.filter(t => t.server === s.url)}
    {@const liveCnt = srvTopics.filter(t => t.connected).length}
    <div class="node-row">
      <span class="node-name">
        <i class="led" class:on={liveCnt > 0 || srvTopics.length === 0}></i>
        {s.name}
      </span>
      <span class="node-stat">
        {srvTopics.length > 0 ? `${liveCnt}/${srvTopics.length} 频道在线` : '已就绪'}
      </span>
    </div>
  {/each}

  <button
    type="button"
    class="dnd-row"
    onclick={() => setDoNotDisturb(!$doNotDisturb)}
    title="按键盘 D 快速切换"
  >
    <span>全局勿扰模式 (D)</span>
    <span class="dnd-state" class:dnd={$doNotDisturb}>
      {$doNotDisturb ? '勿扰已开启' : '通知正常'}
    </span>
  </button>
</div>

<style>
  .nodes-box {
    margin-top: auto; padding: 12px; border-radius: var(--r-md);
    background: #f8fafc; box-shadow: 0 0 0 1px var(--line);
    display: flex; flex-direction: column; gap: 7px;
  }
  .nodes-head { font-size: 11.5px; font-weight: 600; color: #475569; }
  .node-row {
    display: flex; align-items: center; justify-content: space-between;
    font-size: 12px; color: var(--ink-2);
  }
  .node-name { display: inline-flex; align-items: center; gap: 6px; }
  .led { width: 6.5px; height: 6.5px; border-radius: 50%; background: var(--ink-4); display: inline-block; }
  .led.on { background: #16a34a; }
  .node-stat { color: var(--ink-3); font-size: 11.5px; }
  .dnd-row {
    margin-top: 2px; padding: 5px 0 0; border: none; border-top: 1px solid var(--line-row);
    background: transparent; display: flex; align-items: center; justify-content: space-between;
    font-size: 12px; color: var(--ink-2); cursor: pointer;
  }
  .dnd-state { color: #16a34a; font-weight: 600; }
  .dnd-state.dnd { color: var(--warn); }
</style>
