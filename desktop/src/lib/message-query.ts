import type { Message } from './stores/nsfy';

export type MessageSort = 'newest' | 'oldest' | 'priority-desc' | 'priority-asc' | 'title';
export type ReadFilter = 'all' | 'unread' | 'read';
export type TimeFilter = 'all' | 'today' | '7d' | '30d';
export type DeliveryFilter = 'all' | 'popup' | 'silent' | 'bypass';

export interface MessageQuery {
  text: string;
  sort: MessageSort;
  read: ReadFilter;
  priority: number | 'all';
  time: TimeFilter;
  delivery: DeliveryFilter;
  category?: string;
  topic?: string;
}

type QueryMessage = Message & { topicName?: string };

export function queryMessages<T extends QueryMessage>(
  messages: T[],
  query: MessageQuery,
  nowSeconds = Date.now() / 1000,
): T[] {
  const needle = query.text.trim().toLocaleLowerCase();
  const cutoff = timeCutoff(query.time, nowSeconds);
  const result = messages.filter(message => {
    if (query.read !== 'all' && message.read !== (query.read === 'read')) return false;
    if (query.priority !== 'all' && message.priority !== query.priority) return false;
    if (cutoff !== null && message.time < cutoff) return false;
    if (query.topic && message.topicName !== query.topic) return false;
    if (query.category && !matchesPath(message.category, query.category)) return false;
    if (!matchesDelivery(message, query.delivery)) return false;
    return !needle || searchableText(message).includes(needle);
  });
  return result.sort(comparator(query.sort));
}

function searchableText(message: QueryMessage): string {
  return [
    message.title, message.message, message.topicName || '',
    ...(message.tags || []), ...(message.category || []),
  ].join('\n').toLocaleLowerCase();
}

function matchesPath(category: string[], selected: string): boolean {
  const path = (category || []).join('/');
  return path === selected || path.startsWith(`${selected}/`);
}

function matchesDelivery(message: Message, filter: DeliveryFilter): boolean {
  if (filter === 'popup') return message.popup;
  if (filter === 'silent') return !message.popup;
  if (filter === 'bypass') return message.bypassDnd;
  return true;
}

function timeCutoff(filter: TimeFilter, now: number): number | null {
  if (filter === '7d') return now - 7 * 86_400;
  if (filter === '30d') return now - 30 * 86_400;
  if (filter === 'today') {
    const date = new Date(now * 1000);
    date.setHours(0, 0, 0, 0);
    return date.getTime() / 1000;
  }
  return null;
}

function comparator<T extends Message>(sort: MessageSort): (a: T, b: T) => number {
  if (sort === 'oldest') return (a, b) => a.time - b.time || a.id.localeCompare(b.id);
  if (sort === 'priority-desc') return (a, b) => b.priority - a.priority || b.time - a.time;
  if (sort === 'priority-asc') return (a, b) => a.priority - b.priority || b.time - a.time;
  if (sort === 'title') return (a, b) =>
    (a.title || a.message).localeCompare(b.title || b.message, 'zh-CN') || b.time - a.time;
  return (a, b) => b.time - a.time || b.id.localeCompare(a.id);
}
