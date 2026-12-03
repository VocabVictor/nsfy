import assert from 'node:assert/strict';
import test from 'node:test';
import {
  selectPresentation, shouldPresentInsertedNotification, shouldPresentNotification,
} from '../src/lib/notification-policy.ts';

const message = { priority: 4, popup: true, bypassDnd: false };

test('messages not marked for popup stay silent', () => {
  assert.equal(shouldPresentNotification({ ...message, popup: false }, false, []), false);
});

test('do not disturb permits configured priorities', () => {
  assert.equal(shouldPresentNotification(message, true, [4, 5]), true);
  assert.equal(shouldPresentNotification(message, true, [5]), false);
});

test('sender can explicitly bypass do not disturb', () => {
  assert.equal(shouldPresentNotification({ ...message, bypassDnd: true }, true, []), true);
});

test('a newly inserted popup stays eligible even when its read state changes', () => {
  assert.equal(shouldPresentInsertedNotification(true, message, false, []), true);
});

test('a replayed duplicate cannot trigger a second popup', () => {
  assert.equal(shouldPresentInsertedNotification(false, message, false, []), false);
});

test('all four notification modes select a distinct presentation', () => {
  assert.equal(selectPresentation('silent', true), 'none');
  assert.equal(selectPresentation('system', true), 'system');
  assert.equal(selectPresentation('temporary', true), 'temporary');
  assert.equal(selectPresentation('persistent', true), 'persistent');
});

test('system notification requires permission without changing other styles', () => {
  assert.equal(selectPresentation('system', false), 'none');
  assert.equal(selectPresentation('temporary', false), 'temporary');
  assert.equal(selectPresentation('persistent', false), 'persistent');
});
