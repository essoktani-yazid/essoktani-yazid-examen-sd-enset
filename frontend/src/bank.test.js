import test from 'node:test';
import assert from 'node:assert/strict';
import { summarize } from './bank.js';

test('seuls les virements exécutés contribuent au total', () => {
  assert.deepEqual(summarize([{}, {}], [
    { status: 'EXECUTED', amount: 100.01 },
    { status: 'EXECUTED', amount: 200.02 },
    { status: 'PENDING', amount: 300 },
    { status: 'CANCELED', amount: 500 },
  ]), { beneficiaries: 2, pending: 1, executedAmount: 300.03 });
});
