import type { Message } from './stores/nsfy';

export function fmtTime(ts: number): string {
  const now = new Date();
  const d = new Date(ts * 1000);
  const diff = now.getTime() - d.getTime();
  if (diff < 60_000) return '刚刚';
  if (diff < 3600_000) return `${Math.floor(diff / 60_000)} 分钟前`;
  if (diff < 86400_000) return `${Math.floor(diff / 3600_000)} 小时前`;
  const sameDay = (a: Date, b: Date) =>
    a.getFullYear() === b.getFullYear() && a.getMonth() === b.getMonth() && a.getDate() === b.getDate();
  const hm = `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`;
  const yesterday = new Date(now);
  yesterday.setDate(now.getDate() - 1);
  if (sameDay(d, yesterday)) return `昨天 ${hm}`;
  const dayDiff = Math.floor((now.getTime() - d.getTime()) / 86400_000);
  if (dayDiff < 7) {
    const week = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][d.getDay()];
    return `${week} ${hm}`;
  }
  return `${d.getMonth() + 1}月${d.getDate()}日 ${hm}`;
}

export function dateGroup(ts: number): '今天' | '昨天' | '更早' {
  const now = new Date();
  const d = new Date(ts * 1000);
  const sameDay = (a: Date, b: Date) =>
    a.getFullYear() === b.getFullYear() && a.getMonth() === b.getMonth() && a.getDate() === b.getDate();
  if (sameDay(d, now)) return '今天';
  const yesterday = new Date(now);
  yesterday.setDate(now.getDate() - 1);
  if (sameDay(d, yesterday)) return '昨天';
  return '更早';
}

export function priorityColor(priority: number): string {
  if (priority >= 5) return '#e11d48';
  if (priority >= 4) return '#d97706';
  if (priority >= 3) return '#667085';
  return '#98a2b3';
}

export function priorityLabel(priority: number): string {
  if (priority >= 5) return '紧急';
  if (priority >= 4) return '高';
  if (priority >= 3) return '普通';
  return '低';
}

export type CategoryOption = { path: string; depth: number; label: string };

export function categoryOptions(messages: Message[]): CategoryOption[] {
  const paths = new Set<string>();
  for (const message of messages) {
    for (let depth = 1; depth <= (message.category || []).length; depth++) {
      paths.add(message.category.slice(0, depth).join('/'));
    }
  }
  return [...paths]
    .sort((a, b) => a.localeCompare(b, 'zh-CN'))
    .map(path => ({
      path,
      depth: path.split('/').length,
      label: path.split('/').at(-1) || path,
    }));
}

export function matchesCategory(message: Message, selected: string): boolean {
  if (!selected) return true;
  const path = (message.category || []).join('/');
  return path === selected || path.startsWith(`${selected}/`);
}

export function newestFirst<T extends Pick<Message, 'time'>>(messages: T[]): T[] {
  return [...messages].sort((a, b) => b.time - a.time);
}

const TOPIC_THEMES = [
  { fg: '#2b59c3', bg: '#dbe7ff' },
  { fg: '#15803d', bg: '#dcfce7' },
  { fg: '#4338ca', bg: '#e0e7ff' },
  { fg: '#0f766e', bg: '#ccfbf1' },
  { fg: '#b45309', bg: '#fef3c7' },
  { fg: '#9d174d', bg: '#fce7f3' },
  { fg: '#0369a1', bg: '#e0f2fe' },
  { fg: '#475569', bg: '#f1f5f9' },
];

export function topicTheme(name: string): { fg: string; bg: string; glyph: string } {
  const lower = name.toLowerCase();
  if (lower.includes('alert') || lower.includes('alarm') || lower.includes('err') || name.includes('告警')) {
    return { fg: '#b91c1c', bg: '#fee2e2', glyph: '警' };
  }
  if (lower.includes('agent') || lower.includes('codex') || lower.includes('claude') || lower.includes('ai')) {
    return { fg: '#3730a3', bg: '#e0e7ff', glyph: '智' };
  }
  if (lower.includes('deploy') || lower.includes('release') || lower.includes('ci') || lower.includes('build')) {
    return { fg: '#15803d', bg: '#dcfce7', glyph: '发' };
  }
  if (lower.includes('backup') || lower.includes('s3') || lower.includes('db') || lower.includes('sql')) {
    return { fg: '#0f766e', bg: '#ccfbf1', glyph: '备' };
  }
  if (lower.includes('sec') || lower.includes('audit') || lower.includes('auth')) {
    return { fg: '#475569', bg: '#f1f5f9', glyph: '审' };
  }
  let hash = 0;
  for (let i = 0; i < name.length; i++) hash = (hash * 31 + name.charCodeAt(i)) >>> 0;
  const pair = TOPIC_THEMES[hash % TOPIC_THEMES.length];
  const clean = name.replace(/^[#/@_-]+/, '').trim();
  const ch = clean ? [...clean][0].toUpperCase() : '频';
  return { ...pair, glyph: ch };
}

export function topicColor(name: string): string {
  return topicTheme(name).fg;
}

export function extractFirstCodeBlock(markdown: string): string {
  if (!markdown) return '';
  const match = markdown.match(/```[^\n]*\n([\s\S]*?)```/);
  return match ? match[1].trim() : '';
}

export function plainSnippet(markdown: string, maxLen = 68): string {
  if (!markdown) return '';
  const stripped = markdown
    .replace(/```[\s\S]*?```/g, ' [代码片段] ')
    .replace(/[#>*_`~\[\]()]/g, ' ')
    .replace(/\s+/g, ' ')
    .trim();
  return stripped.length > maxLen ? `${stripped.slice(0, maxLen)}…` : stripped;
}
