import assert from 'node:assert/strict';
import test from 'node:test';
import { queryMessages } from '../src/lib/message-query.ts';

function message(id, time, overrides = {}) {
  return {
    id, time, title: '', message: '', priority: 3, tags: [], category: [],
    popup: false, bypassDnd: false, read: false, ...overrides,
  };
}

const defaults = {
  text: '', sort: 'newest', read: 'all', priority: 'all',
  time: 'all', delivery: 'all', category: '', topic: '',
};

test('search covers title, body, tags, category, and topic', () => {
  const values = [
    message('title', 1, { title: 'Build complete' }),
    message('body', 2, { message: '数据库备份' }),
    message('tag', 3, { tags: ['release'] }),
    message('category', 4, { category: ['AI助手', 'Codex'] }),
    message('topic', 5, { topicName: 'agent-events' }),
  ];
  for (const [text, id] of [['BUILD', 'title'], ['备份', 'body'], ['release', 'tag'], ['codex', 'category'], ['agent-events', 'topic']]) {
    assert.deepEqual(queryMessages(values, { ...defaults, text }).map(item => item.id), [id]);
  }
});

test('filters compose across state, priority, time, delivery, category, and topic', () => {
  const now = 2_000_000;
  const values = [
    message('match', now - 10, {
      read: true, priority: 5, popup: true, bypassDnd: true,
      category: ['AI助手', 'Codex'], topicName: 'agents',
    }),
    message('other', now - 10, { read: false, priority: 4, topicName: 'alerts' }),
  ];
  const result = queryMessages(values, {
    ...defaults, read: 'read', priority: 5, time: 'today', delivery: 'bypass',
    category: 'AI助手', topic: 'agents',
  }, now);
  assert.deepEqual(result.map(item => item.id), ['match']);
});

test('all five sort modes are deterministic', () => {
  const values = [
    message('b', 10, { title: '乙', priority: 2 }),
    message('a', 20, { title: '甲', priority: 5 }),
    message('c', 30, { title: '丙', priority: 5 }),
  ];
  assert.deepEqual(queryMessages(values, { ...defaults, sort: 'newest' }).map(x => x.id), ['c', 'a', 'b']);
  assert.deepEqual(queryMessages(values, { ...defaults, sort: 'oldest' }).map(x => x.id), ['b', 'a', 'c']);
  assert.deepEqual(queryMessages(values, { ...defaults, sort: 'priority-desc' }).map(x => x.id), ['c', 'a', 'b']);
  assert.deepEqual(queryMessages(values, { ...defaults, sort: 'priority-asc' }).map(x => x.id), ['b', 'c', 'a']);
  assert.deepEqual(queryMessages(values, { ...defaults, sort: 'title' }).map(x => x.id), ['c', 'a', 'b']);
});
