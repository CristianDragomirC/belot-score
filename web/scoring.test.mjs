// Same cases as the Android ScoringTest.kt. Run: node --test web/
import test from 'node:test';
import assert from 'node:assert/strict';
import { scoreGame, totals, winner, autoFillCards, handFrom, penaltyHand, outOf, gameWinner, currentTarget } from './scoring.js';

const rules = { target: 101, tieHangs: true };
const R = (points, taker, extra = {}) => ({ points, taker, combos: [], ...extra });
const one = (r, ru = rules) => scoreGame([r], ru)[0];

test('taker makes it', () => {
  const r = one(R([10, 6], 0));
  assert.equal(r.outcome, 'MADE'); assert.deepEqual(r.points, [10, 6]);
});
test('team falls inside', () => assert.deepEqual(one(R([7, 11], 0)).points, [0, 18]));
test('3 players inside goes to highest', () => {
  const r = one(R([5, 4, 7], 0));
  assert.deepEqual(r.points, [0, 4, 12]); assert.deepEqual(r.insideTo, [2]);
});
test('must beat each opponent', () => assert.equal(one(R([6, 5, 5], 0)).outcome, 'MADE'));
test('level opponents split', () => assert.deepEqual(one(R([3, 6, 6], 0)).points, [0, 8, 7]));
test('tie hangs', () => {
  const res = scoreGame([R([8, 8], 0), R([5, 11], 1)], rules);
  assert.equal(res[0].outcome, 'TIE'); assert.deepEqual(res[0].points, [0, 8]);
  assert.equal(res[0].hangingAfter, 8); assert.deepEqual(res[1].points, [5, 19]);
  assert.deepEqual(totals(res, 2), [5, 27]);
});
test('tie without rule is inside', () => assert.deepEqual(one(R([8, 8], 0), { ...rules, tieHangs: false }).points, [0, 16]));
test('negative points', () => assert.deepEqual(one(R([-2, 18], 1)).points, [-2, 18]));
test('manual', () => assert.deepEqual(one(R([1, 2], 0, { manual: [20, 0] })).points, [20, 0]));
test('winner', () => {
  assert.equal(winner([100, 99], 101), null); assert.equal(winner([101, 60], 101), 0);
  assert.equal(winner([105, 110, 20], 101), 1); assert.equal(winner([105, 105], 101), null);
});
test('autofill', () => {
  assert.deepEqual(autoFillCards([10, null]), [10, 6]);
  assert.deepEqual(autoFillCards([5, 4, null]), [5, 4, 7]);
  assert.equal(autoFillCards([5, null, null]), null);
  assert.deepEqual(autoFillCards([-2, null]), [-2, 18]);
});
test('combos add to cards', () => {
  const r = handFrom([9, 7], [['TERTA', 'BELOT'], ['SUTA']], 0);
  assert.deepEqual(r.points, [13, 17]); assert.deepEqual(one(r).points, [0, 30]);
});
test('penalty as typed, keeps hanging', () => {
  const res = scoreGame([R([8, 8], 0), penaltyHand([-10, 0])], rules);
  assert.deepEqual(res[1].points, [-10, 0]); assert.equal(res[1].hangingAfter, 8);
});
test('outOf', () => {
  assert.equal(outOf(handFrom([9, 7], [['TERTA'], ['CINQUANTE']], 0)), 23);
  assert.equal(outOf(penaltyHand([-10, 0])), null);
});
test('third bolt costs 10', () => {
  const inside = R([5, 11], 0);
  const res = scoreGame([inside, inside, R([10, 6], 0), inside, inside], rules);
  assert.deepEqual(res[0].bolts, { 0: 1 }); assert.deepEqual(res[1].bolts, { 0: 2 });
  assert.deepEqual(res[2].bolts, {}); assert.deepEqual(res[3].bolts, { 0: 3 });
  assert.deepEqual(res[3].points, [-10, 16]); assert.deepEqual(res[3].boltCounts, [0, 0]);
  assert.deepEqual(res[4].boltCounts, [1, 0]);
});
test('manual bolt choice', () => {
  assert.deepEqual(one(R([5, 11], 0, { bolts: [1] })).bolts, { 1: 1 });
  assert.deepEqual(one(R([5, 11], 0, { bolts: [] })).bolts, {});
});
test('four 8s cancel all combinations except Bella', () => {
  const r = handFrom([9, 7], [['SUTA', 'BELOT'], ['FOUR_8', 'TERTA']], 0);
  assert.deepEqual(r.points, [11, 7]); assert.equal(outOf(r), 18);
});
test('Belot combination wins at once', () => {
  const r = handFrom([16, 0], [['ALL_TRUMPS'], []], 0);
  assert.equal(gameWinner([r], [16, 0], 101), 0);
  assert.equal(gameWinner([R([16, 0], 0)], [16, 0], 101), null);
});
test('taker team with less (cards + combinations) gets a bolt; other team takes everything', () => {
  // Team 1 played: 9 card points + Tierce (2) = 11. Team 2: 7 card points + Fifty (5) = 12.
  const r = one(handFrom([9, 7], [['TERTA'], ['CINQUANTE']], 0));
  assert.equal(r.outcome, 'INSIDE');
  assert.deepEqual(r.points, [0, 23]);
  assert.deepEqual(r.bolts, { 0: 1 });
});
test('double hand: all points doubled', () => {
  assert.deepEqual(one(R([10, 6], 0, { doubled: true })).points, [20, 12]);
});
test('double hand: taker with less gets a bolt, other team takes everything doubled', () => {
  const r = one(handFrom([9, 7], [['TERTA'], ['CINQUANTE']], 0, null, null, true));
  assert.equal(r.outcome, 'INSIDE');
  assert.deepEqual(r.points, [0, 46]);
  assert.deepEqual(r.bolts, { 0: 1 });
});
test('double hand: tie holds doubled points; manual never doubled', () => {
  const r = one(R([8, 8], 0, { doubled: true }));
  assert.deepEqual(r.points, [0, 16]); assert.equal(r.hangingAfter, 16);
  assert.deepEqual(one(R([3, 4], null, { manual: [3, 4], doubled: true })).points, [3, 4]);
});
test('level above 100: game goes to 151', () => {
  const lvl = [R([0, 0], null, { manual: [105, 105] })];
  assert.equal(currentTarget(scoreGame(lvl, rules), 2, 101), 151);
  const more = [...lvl, R([0, 0], null, { manual: [16, 0] })];
  const res = scoreGame(more, rules);
  assert.equal(currentTarget(res, 2, 101), 151);
  assert.equal(gameWinner(more, totals(res, 2), 151), null);
  assert.equal(currentTarget(scoreGame([R([0, 0], null, { manual: [110, 105] })], rules), 2, 101), 101);
  assert.equal(currentTarget(scoreGame([R([0, 0], null, { manual: [90, 90] })], rules), 2, 101), 101);
});
