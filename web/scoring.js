// Pure scoring logic for Moldovan Belot, ported from the Android app (Scoring.kt).
// A "side" is a player (3-player game) or a team (4-player game).

export const HAND_POINTS = 16;
export const BOLTS_FOR_PENALTY = 3;
export const BOLT_PENALTY = 10;

export const COMBOS = {
  BELOT: { value: 2, ro: 'Bella', en: 'Bella', ru: 'Белла' },
  TERTA: { value: 2, ro: 'Tărț', en: 'Tierce', ru: 'Терц' },
  CINQUANTE: { value: 5, ro: 'Jumate de sută', en: 'Fifty', ru: 'Полсотни' },
  SUTA: { value: 10, ro: 'O sută', en: 'Hundred', ru: 'Сотня' },
  CAREU: { value: 10, ro: 'Patru de Q, K, 10 sau A', en: 'Four Q, K, 10 or A', ru: 'Четыре Q, K, 10 или A' },
  CAREU_9: { value: 15, ro: 'Patru de 9', en: 'Four 9s', ru: 'Четыре девятки' },
  CAREU_J: { value: 20, ro: 'Patru de J', en: 'Four jacks', ru: 'Четыре валета' },
};
export const COMBO_KEYS = Object.keys(COMBOS);

const comboSum = (list) => (list || []).reduce((s, c) => s + (COMBOS[c]?.value || 0), 0);

/** What the hand was played out of: 16 plus every combination. Null for typed-in scores. */
export function outOf(round) {
  if (!round.cards || round.manual) return null;
  return HAND_POINTS + (round.combos || []).reduce((s, side) => s + comboSum(side), 0);
}

export function penaltyHand(points) {
  return { points, taker: null, manual: points, penalty: true, combos: [] };
}

/** Builds a hand: each side's total is its card points plus its combinations. */
export function handFrom(cards, combos, taker, manual = null, bolts = null) {
  return {
    points: cards.map((c, i) => c + comboSum(combos[i])),
    taker, manual, cards, combos, bolts, penalty: false,
  };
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

export function scoreHand(round, rules) {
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
    if (hand.outcome === 'TIE') hanging += round.points[round.taker];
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
