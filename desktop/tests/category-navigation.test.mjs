import assert from 'node:assert/strict';
import test from 'node:test';
import { categoryOptions, matchesCategory, newestFirst } from '../src/lib/message-format.ts';

function message(id, category) {
  return {
    id, category, time: 1, title: '', message: '', priority: 3,
    tags: [], popup: false, bypassDnd: false, read: false,
  };
}

test('category navigation keeps one entry per hierarchy node', () => {
  const options = categoryOptions([
    message('1', ['AI-assistants', 'Claude-Code']),
    message('2', ['AI-assistants', 'Codex']),
    message('3', ['AI-assistants', 'Codex']),
  ]);

  assert.deepEqual(options, [
    { path: 'AI-assistants', depth: 1, label: 'AI-assistants' },
    { path: 'AI-assistants/Claude-Code', depth: 2, label: 'Claude-Code' },
    { path: 'AI-assistants/Codex', depth: 2, label: 'Codex' },
  ]);
});

test('selecting a parent includes all descendant messages', () => {
  const nested = message('1', ['agents', 'desktop', 'codex', 'completed']);
  assert.equal(matchesCategory(nested, 'agents'), true);
  assert.equal(matchesCategory(nested, 'agents/desktop'), true);
  assert.equal(matchesCategory(nested, 'agents/mobile'), false);
});

test('topic messages are presented newest first without mutating the store order', () => {
  const stored = [message('old', []), message('new', [])];
  stored[0].time = 10;
  stored[1].time = 20;

  assert.deepEqual(newestFirst(stored).map(item => item.id), ['new', 'old']);
  assert.deepEqual(stored.map(item => item.id), ['old', 'new']);
});
