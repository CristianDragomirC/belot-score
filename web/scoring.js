// Pure scoring logic for Moldovan Belot, ported from the Android app (Scoring.kt).
// A "side" is a player (3-player game) or a team (4-player game).

export const HAND_POINTS = 16;
export const BOLTS_FOR_PENALTY = 3;
export const BOLT_PENALTY = 10;

// Combinations as listed on belot.md/reguli. value is in game points (the site's points divided by 10).
// Specials (with an effect instead of points) are only played with 4 players.
const T = (ro, en, ru) => ({ ro, en, ru });
export const COMBOS = {
  BELOT: { value: 2, title: T('Bella', 'Bella', 'Белла'), desc: T('Q și K de coz', 'Q and K of trumps', 'Q и K козырей') },
  TERTA: { value: 2, title: T('Tărț', 'Tierce', 'Терц'), desc: T('3 cărți la rând', '3 in a row', '3 карты подряд') },
  CINQUANTE: { value: 5, title: T('Jumate de sută', 'Fifty', 'Полсотни'), desc: T('4 cărți la rând', '4 in a row', '4 карты подряд') },
  SUTA: { value: 10, title: T('O sută', 'Hundred', 'Сотня'), desc: T('5 cărți la rând', '5 in a row', '5 карт подряд') },
  CAREU: { value: 10, title: T('Patru de Q, K, 10 sau A', 'Four Q, K, 10 or A', 'Четыре Q, K, 10 или A'), desc: T('4 cărți de același fel', '4 of the same rank', '4 карты одного достоинства') },
  CAREU_9: { value: 15, title: T('Patru de 9', 'Four 9s', 'Четыре девятки') },
  CAREU_J: { value: 20, title: T('Patru de J', 'Four jacks', 'Четыре валета') },
  ALL_TRUMPS: {
    value: 0, title: T('Combinația Belot', 'Belot combination', 'Комбинация Белот'),
    desc: T('toate cele 8 cărți sunt de coz', 'all 8 cards are trumps', 'все 8 карт козырные'),
    effect: T('câștig instant', 'instant win', 'мгновенная победа'),
  },
  FOUR_8: {
    value: 0, title: T('Patru de 8', 'Four 8s', 'Четыре восьмёрки'),
    effect: T('anulează combinațiile tuturor, în afară de Bella', "cancels everyone's combinations except Bella", 'отменяет комбинации всех, кроме Беллы'),
  },
  FOUR_7: {
    value: 0, title: T('Patru de 7', 'Four 7s', 'Четыре семёрки'),
    effect: T('runda se anulează, cărțile se împart din nou', 'the hand is cancelled and dealt again', 'раздача отменяется, карты сдаются заново'),
  },
};
export const COMBO_KEYS = Object.keys(COMBOS);

/** With Patru de 8 in a hand, every combination except Bella is cancelled. */
export function countedCombos(combos) {
  const all = (combos || []).flat();
  return all.includes('FOUR_8') ? combos.map((side) => (side || []).filter((c) => c === 'BELOT')) : (combos || []);
}

const comboSum = (list) => (list || []).reduce((s, c) => s + (COMBOS[c]?.value || 0), 0);

/** What the hand was played out of: 16 plus every combination. Null for typed-in scores. */
export function outOf(round) {
  if (!round.cards || round.manual) return null;
  return HAND_POINTS + countedCombos(round.combos).reduce((s, side) => s + comboSum(side), 0);
}

export function penaltyHand(points) {
  return { points, taker: null, manual: points, penalty: true, combos: [] };
}

/** Builds a hand: each side's total is its card points plus its combinations. */
export function handFrom(cards, combos, taker, manual = null, bolts = null, doubled = false) {
  const counted = countedCombos(combos);
  return {
    points: cards.map((c, i) => c + comboSum(counted[i])),
    taker, manual, cards, combos, bolts, penalty: false, doubled,
  };
}

/** 2 for a double hand (the taker played double), else 1. Typed-in scores are never doubled. */
export function multiplier(round) {
  return round.doubled && !round.manual ? 2 : 1;
}

/** Fills in the one side not typed so the cards add up to 16. Null if not exactly one is missing. */
export function autoFillCards(typed, total = HAND_POINTS) {
  const missing = typed.filter((t) => t == null).length;
  if (missing !== 1) return null;
  const rest = total - typed.reduce((s, t) => s + (t ?? 0), 0);
  return typed.map((t) => t ?? rest);
}

export function boltSides(round, outcome) {
  if (round.bolts) return round.bolts;
  return outcome === 'INSIDE' && round.taker != null ? [round.taker] : [];
}

/** In a double hand every point counts twice (also what the taker loses when they fall inside). */
export function scoreHand(round, rules) {
  const hand = scoreHandOnce(round, rules);
  const m = multiplier(round);
  return m === 1 ? hand : { ...hand, points: hand.points.map((p) => p * m) };
}

function scoreHandOnce(round, rules) {
  if (round.manual) return { outcome: 'MANUAL', points: [...round.manual], insideTo: [] };
  const totals = round.points;
  const taker = round.taker;
  if (taker == null) return { outcome: 'NO_TAKER', points: [...totals], insideTo: [] };
  const takerTotal = totals[taker];
  const opponents = totals.map((_, i) => i).filter((i) => i !== taker);
  const bestOpp = Math.max(...opponents.map((i) => totals[i]));
  if (takerTotal > bestOpp) return { outcome: 'MADE', points: [...totals], insideTo: [] };
  if (takerTotal === bestOpp && rules.tieHangs) {
    const pts = [...totals]; pts[taker] = 0;
    return { outcome: 'TIE', points: pts, insideTo: [] };
  }
  const best = opponents.filter((i) => totals[i] === bestOpp);
  const pts = [...totals]; pts[taker] = 0;
  const share = Math.trunc(takerTotal / best.length);
  let rest = takerTotal - share * best.length;
  for (const o of best) {
    pts[o] += share + (rest > 0 ? 1 : 0);
    if (rest > 0) rest--;
  }
  return { outcome: 'INSIDE', points: pts, insideTo: best };
}

/** Scores all hands in order, applying held (tie) points and bolts. */
export function scoreGame(rounds, rules) {
  let hanging = 0;
  const boltCount = new Array(rounds[0]?.points.length || 0).fill(0);
  return rounds.map((round) => {
    const hand = scoreHand(round, rules);
    const pts = [...hand.points];
    let released = 0, releasedTo = null;
    if (hanging > 0 && hand.outcome !== 'TIE' && hand.outcome !== 'MANUAL') {
      const max = Math.max(...pts);
      const leaders = pts.map((_, i) => i).filter((i) => pts[i] === max);
      if (leaders.length === 1) {
        pts[leaders[0]] += hanging;
        released = hanging; releasedTo = leaders[0]; hanging = 0;
      }
    }
    if (hand.outcome === 'TIE') hanging += round.points[round.taker] * multiplier(round);
    const bolts = {};
    for (const side of boltSides(round, hand.outcome)) {
      if (side < 0 || side >= boltCount.length) continue;
      boltCount[side] += 1;
      bolts[side] = boltCount[side];
      if (boltCount[side] >= BOLTS_FOR_PENALTY) {
        pts[side] -= BOLT_PENALTY;
        boltCount[side] = 0;
      }
    }
    return {
      outcome: hand.outcome, points: pts, hangingAfter: hanging,
      releasedHanging: released, releasedTo, insideTo: hand.insideTo,
      bolts, boltCounts: [...boltCount],
    };
  });
}

export function totals(results, sides) {
  return Array.from({ length: sides }, (_, i) => results.reduce((s, r) => s + r.points[i], 0));
}

/** Highest score at or above the target. Null if nobody reached it, or the leaders are level. */
export function winner(tot, target) {
  if (!tot.length) return null;
  const max = Math.max(...tot);
  if (max < target) return null;
  const leaders = tot.map((_, i) => i).filter((i) => tot[i] === max);
  return leaders.length === 1 ? leaders[0] : null;
}

/** The side that showed Combinația Belot wins the game at once (first time it happens). */
export function instantWinner(rounds) {
  for (const r of rounds) {
    if (r.manual) continue;
    const side = (r.combos || []).findIndex((c) => (c || []).includes('ALL_TRUMPS'));
    if (side >= 0) return side;
  }
  return null;
}

export function gameWinner(rounds, tot, target) {
  return instantWinner(rounds) ?? winner(tot, target);
}

/** How far the game goes past the target when the leaders are level above it (101 -> 151). */
export const TIE_EXTENSION = 50;

/**
 * The target the game is played to now. If after any hand the leaders were level at or above
 * the target (e.g. both teams over 100 with the same score), the game goes on to target + 50 (151).
 */
export function currentTarget(results, sides, target) {
  const running = new Array(sides).fill(0);
  for (const r of results) {
    for (let i = 0; i < sides; i++) running[i] += r.points[i] || 0;
    const max = Math.max(...running);
    if (max >= target && running.filter((x) => x === max).length >= 2) return target + TIE_EXTENSION;
  }
  return target;
}
