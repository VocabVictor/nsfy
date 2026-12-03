# nsfy Design System (Plan 3 — Nordic Mist Rich Channel Stream)

## Mode & Architecture
- **Archetype:** Telegram Desktop / Lark (飞书) Conversational Notification Hub + Persistent Quick-Publish Studio.
- **Desktop 3-Zone Flow:**
  1. **Left Conversation Roster (`268px`, `#FFFFFF`):** Rich 2-line channel items with 38×38 pastel semantic avatars (`警 / 智 / 发 / 备 / 审`), live connection dot, latest message timestamp, 1-line message preview, and semantic unread count badges.
  2. **Center Full-Readable Stream (`flex: 1`, `#EEF2F6` Nordic Mist):** Sticky frosted header (`backdrop-filter: blur(14px)`) + full-readable rounded cards (`12px`, `#FFFFFF`) rendering complete Markdown & `#F4F6FA` code blocks inline without requiring modal drawers, paired with one-click `复制代码` / `复制全文` / `标为已读` / `详情 / 回复` / `回收`.
  3. **Right Persistent Studio (`306px`, `#FFFFFF`):** Always-ready quick composer (`Ctrl + Enter`), custom server/channel popover selector (zero raw `<select>`), 4-segment priority bar, iOS/macOS switches, and bottom live server status + DND (`D`) monitor.
- **Android Native Sync:** Material 3 `NavigationBar` / `NavigationRail`, Nordic Mist `#EEF2F6` canvas, 38dp pastel channel avatars with latest message preview in `TopicListScreen`, and inline rich Markdown/code stream cards in `TimelineScreen` & `TopicDetailScreen`.

## Tokens
- **Surfaces:** `--bg-list: #ffffff`, `--bg-mist: #eef2f6`, `--bg-sheet: #ffffff`, `--bg-inset: #f1f5f9`, `--bg-subtle: #f4f6fa`, `--bg-selected: #eaf0fb`.
- **Ink:** `--ink-1: #0f172a`, `--ink-2: #334155`, `--ink-3: #64748b`, `--ink-4: #94a3b8`.
- **Accent & Semantic:** `--accent: #2b59c3` (`--accent-soft: #eaf0fb`), `--ok: #15803d` (`#dcfce7`), `--warn: #d97706` (`#fef3c7`), `--danger: #dc2626` (`#fee2e2`).
- **Elevation & Motion:** Whisper-soft card ring + shadow (`0 1px 3px rgba(15,23,42,0.05), 0 0 0 1px rgba(15,23,42,0.06)`), tactile `:active { transform: scale(0.97) }`, custom `--ease-out: cubic-bezier(0.23, 1, 0.32, 1)`, `@media (prefers-reduced-motion: reduce)` guard.
