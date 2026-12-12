// Belot score keeper for iPhone (and any phone browser). Same features as the Android app.
import {
  HAND_POINTS, BOLTS_FOR_PENALTY, BOLT_PENALTY, COMBOS, COMBO_KEYS,
  scoreGame, totals as sumTotals, gameWinner, currentTarget, multiplier, autoFillCards, handFrom, countedCombos, penaltyHand, outOf, boltSides,
} from './scoring.js';
import { Ro, En, Ru } from './strings.js';

const LANGS = { ro: Ro, en: En, ru: Ru };

// ------------------------------------------------------------------ storage (same JSON shape as Android)

const store = {
  get lang() { return localStorage.getItem('belot.lang') || 'ro'; },
  set lang(v) { localStorage.setItem('belot.lang', v); },
  load() {
    try { return JSON.parse(localStorage.getItem('belot.games') || '[]'); } catch { return []; }
  },
  save(games) { localStorage.setItem('belot.games', JSON.stringify(games)); },
};

let games = store.load();
let lang = store.lang;
let S = LANGS[lang] || Ro;

const results = (g) => scoreGame(g.rounds, g.rules);
const gameTotals = (g) => sumTotals(results(g), g.names.length);
const targetOf = (g) => currentTarget(results(g), g.names.length, g.rules.target);
const winnerOf = (g) => gameWinner(g.rounds, gameTotals(g), targetOf(g));

function update(newGames) { games = newGames; store.save(games); }
function replace(game) { update(games.map((g) => (g.id === game.id ? game : g))); }
const findGame = (id) => games.find((g) => g.id === id);

// ------------------------------------------------------------------ tiny DOM helper

function h(tag, props = {}, ...children) {
  const el = document.createElement(tag);
  for (const [k, v] of Object.entries(props || {})) {
    if (v == null || v === false) continue;
    if (k === 'class') el.className = v;
    else if (k === 'html') el.innerHTML = v;
    else if (k.startsWith('on')) el.addEventListener(k.slice(2).toLowerCase(), v);
    else if (k === 'style') el.style.cssText = v;
    else el.setAttribute(k, v === true ? '' : v);
  }
  for (const c of children.flat(Infinity)) {
    if (c == null || c === false) continue;
    el.append(c instanceof Node ? c : document.createTextNode(String(c)));
  }
  return el;
}

const ICON = {
  back: '<svg viewBox="0 0 24 24"><path d="M15 4l-8 8 8 8" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"/></svg>',
  plus: '<svg viewBox="0 0 24 24"><path d="M12 5v14M5 12h14" stroke="currentColor" stroke-width="2.6" stroke-linecap="round"/></svg>',
  trash: '<svg viewBox="0 0 24 24"><path d="M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/></svg>',
  undo: '<svg viewBox="0 0 24 24"><path d="M9 14L4 9l5-5M4 9h10a6 6 0 010 12h-3" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"/></svg>',
  warn: '<svg viewBox="0 0 24 24"><path d="M12 3l10 18H2L12 3zM12 10v5M12 18v.5" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"/></svg>',
};
const icon = (name) => h('span', { class: 'icon', html: ICON[name] });

// ------------------------------------------------------------------ dialogs (no browser alerts)

function dialog({ title, body, actions }) {
  const close = () => { overlay.classList.add('closing'); setTimeout(() => overlay.remove(), 180); };
  const overlay = h('div', { class: 'overlay', onclick: (e) => { if (e.target === overlay) close(); } },
    h('div', { class: 'dialog', role: 'dialog' },
      h('div', { class: 'dialog-title' }, title),
      body ? h('div', { class: 'dialog-body' }, body) : null,
      h('div', { class: 'dialog-actions' },
        actions.map((a) => h('button', {
          class: 'dialog-btn' + (a.danger ? ' danger' : '') + (a.bold ? ' bold' : ''),
          onclick: () => { if (a.run?.() !== false) close(); },
        }, a.label)),
      ),
    ),
  );
  document.body.append(overlay);
  return overlay;
}

// ------------------------------------------------------------------ number input helpers

/** Keeps digits and an optional leading minus sign. */
function signedInput(v, maxDigits) {
  const digits = v.replace(/\D/g, '').slice(0, maxDigits);
  return v.trimStart().startsWith('-') ? '-' + digits : digits;
}
const flipSign = (v) => (v.startsWith('-') ? v.slice(1) : '-' + v);
const toInt = (v) => { const n = parseInt(v, 10); return Number.isNaN(n) ? 0 : n; };

/** A number field with a ± button, because the iPhone number pad has no minus key. */
function numberField({ value, maxDigits, placeholder, big, label, onChange }) {
  const input = h('input', {
    type: 'text', inputmode: 'numeric', pattern: '-?[0-9]*', autocomplete: 'off',
    class: 'num-input' + (big ? ' big' : ''), placeholder: placeholder || '', 'aria-label': label || '',
  });
  input.value = value;
  input.addEventListener('input', () => {
    const v = signedInput(input.value, maxDigits);
    if (v !== input.value) input.value = v;
    onChange(v);
  });
  input.addEventListener('focus', () => setTimeout(() => input.select(), 0));
  const sign = h('button', {
    class: 'sign-btn', type: 'button', 'aria-label': '±',
    onpointerdown: (e) => e.preventDefault(), // keep the keyboard open
    onclick: () => { input.value = flipSign(input.value); onChange(input.value); },
  }, '±');
  const wrap = h('div', { class: 'num-field' }, label ? h('label', { class: 'num-label' }, label) : null, h('div', { class: 'num-row' }, input, sign));
  wrap.set = (v) => { input.value = v; };
  wrap.input = input;
  return wrap;
}

// ------------------------------------------------------------------ navigation

const app = document.getElementById('app');
let screen = null;

function go(next, { replaceState = false } = {}) {
  screen = next;
  if (replaceState) history.replaceState(next, '');
  else history.pushState(next, '');
  render();
}
window.addEventListener('popstate', (e) => {
  screen = e.state || { name: 'home' };
  render();
});

function render() {
  document.querySelectorAll('.overlay').forEach((o) => o.remove());
  document.documentElement.lang = lang;
  app.innerHTML = '';
  const view = ({
    home: Home, newGame: NewGame, play: Play, hand: HandEntry, penalty: Penalty,
  }[screen.name] || Home)(screen);
  app.append(view);
  window.scrollTo(0, 0);
}

function navBar({ title, back, actions = [] }) {
  return h('header', { class: 'nav' },
    h('div', { class: 'nav-side left' },
      back ? h('button', { class: 'nav-btn back', onclick: back, 'aria-label': S.back }, icon('back'), h('span', {}, S.back)) : null),
    h('div', { class: 'nav-title' }, title),
    h('div', { class: 'nav-side right' }, actions),
  );
}

/** Floating buttons that slide away while scrolling down and come back on scrolling up. */
function hidingFab(fab) {
  let lastY = window.scrollY;
  const onScroll = () => {
    if (!fab.isConnected) { window.removeEventListener('scroll', onScroll); return; }
    const y = window.scrollY;
    const atEnd = window.innerHeight + y >= document.documentElement.scrollHeight - 4;
    if (y > lastY + 4 && !atEnd && y > 20) fab.classList.add('hidden');
    else if (y < lastY - 4 || atEnd) fab.classList.remove('hidden');
    lastY = y;
  };
  window.addEventListener('scroll', onScroll, { passive: true });
  return fab;
}

// ------------------------------------------------------------------ Home

function Home() {
  const isStandalone = window.navigator.standalone || matchMedia('(display-mode: standalone)').matches;
  const isIos = /iPhone|iPad|iPod/.test(navigator.userAgent) || (navigator.platform === 'MacIntel' && navigator.maxTouchPoints > 1);
  const setLang = (l) => { lang = l; S = LANGS[l]; store.lang = l; render(); };

  const fmt = new Intl.DateTimeFormat(S.dateLocale, { day: 'numeric', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' });

  const list = games.length === 0
    ? h('div', { class: 'empty', html: S.noGames })
    : h('div', { class: 'list' }, [...games].reverse().map((g) => {
      const tot = gameTotals(g);
      const w = gameWinner(g.rounds, tot, targetOf(g));
      return h('div', { class: 'card game-card', onclick: () => go({ name: 'play', id: g.id }) },
        h('div', { class: 'grow' },
          h('div', { class: 'game-line' }, g.names.map((n, i) => h('span', { class: 'gl-item' + (w === i ? ' win' : '') }, `${n} `, h('b', {}, tot[i])))),
          h('div', { class: 'sub' }, `${fmt.format(new Date(g.id))} · ${w != null ? S.winnerIs(g.names[w]) : S.inProgress} · ${S.toTarget(targetOf(g))}`),
        ),
        h('button', {
          class: 'icon-btn', 'aria-label': S.delete,
          onclick: (e) => {
            e.stopPropagation();
            dialog({
              title: S.deleteGameQ, body: g.names.join(' vs '),
              actions: [{ label: S.cancel }, { label: S.delete, danger: true, bold: true, run: () => { update(games.filter((x) => x.id !== g.id)); render(); } }],
            });
          },
        }, icon('trash')),
      );
    }));

  return h('div', { class: 'screen' },
    navBar({
      title: '',
      actions: h('div', { class: 'segmented small' },
        ['ro', 'en', 'ru'].map((l) => h('button', { class: lang === l ? 'on' : '', onclick: () => setLang(l) }, l.toUpperCase()))),
    }),
    h('main', { class: 'content' },
      h('h1', { class: 'large-title' }, S.appTitle),
      isIos && !isStandalone ? h('div', { class: 'hint' }, S.installHint) : null,
      list,
    ),
    hidingFab(h('div', { class: 'fab-stack' },
      h('button', { class: 'fab', onclick: () => go({ name: 'newGame' }) }, icon('plus'), S.newGame))),
  );
}

// ------------------------------------------------------------------ New game

function NewGame() {
  const last = games[games.length - 1]?.names;
  let players = last?.length === 3 ? 3 : 4;
  const names3 = last?.length === 3 ? [...last] : [1, 2, 3].map(S.player);
  const names4 = last?.length === 2 ? [...last] : [...S.defaultTeams];
  let targetText = '101';
  let tieHangs = true;

  const namesBox = h('div', { class: 'group' });
  const namesTitle = h('div', { class: 'section-title' });
  const startBtn = h('button', { class: 'primary-btn', onclick: start }, S.startGame);

  function drawNames() {
    const list = players === 3 ? names3 : names4;
    namesTitle.textContent = players === 3 ? S.playerNames : S.teamNames;
    namesBox.innerHTML = '';
    list.forEach((n, i) => {
      const label = players === 3 ? S.player(i + 1) : S.team(i + 1);
      const inp = h('input', { class: 'text-input', type: 'text', placeholder: label, autocapitalize: 'words', enterkeyhint: 'next' });
      inp.value = n;
      inp.addEventListener('input', () => { list[i] = inp.value; });
      inp.addEventListener('focus', () => inp.select());
      namesBox.append(h('label', { class: 'row-field' }, h('span', { class: 'row-label' }, label), inp));
    });
    segPlayers.querySelectorAll('button').forEach((b, i) => b.classList.toggle('on', (i === 0 ? 3 : 4) === players));
  }
  const segPlayers = h('div', { class: 'segmented' },
    h('button', { onclick: () => { players = 3; drawNames(); } }, S.threePlayers),
    h('button', { onclick: () => { players = 4; drawNames(); } }, S.fourPlayers));

  const targetInput = h('input', { class: 'text-input target-input', type: 'text', inputmode: 'numeric', pattern: '[0-9]*' });
  targetInput.value = targetText;
  const chips = ['51', '101', '151'].map((t) => h('button', { class: 'chip', onclick: () => { targetText = t; targetInput.value = t; syncTarget(); } }, t));
  function syncTarget() {
    chips.forEach((c) => c.classList.toggle('on', c.textContent === targetText));
    startBtn.disabled = !(toInt(targetText) > 0);
  }
  targetInput.addEventListener('input', () => { targetText = targetInput.value.replace(/\D/g, '').slice(0, 5); targetInput.value = targetText; syncTarget(); });

  function start() {
    const list = players === 3 ? names3 : names4;
    const names = list.map((n, i) => n.trim() || (players === 3 ? S.player(i + 1) : S.team(i + 1)));
    const g = { id: Date.now(), names, rules: { target: toInt(targetText), tieHangs }, rounds: [] };
    update([...games, g]);
    go({ name: 'play', id: g.id }, { replaceState: true });
  }

  const view = h('div', { class: 'screen' },
    navBar({ title: S.newGame, back: () => history.back() }),
    h('main', { class: 'content form' },
      h('div', { class: 'section-title' }, S.howManyPlayers), segPlayers,
      namesTitle, namesBox,
      h('div', { class: 'section-title' }, S.playTo),
      h('div', { class: 'chip-row' }, chips, targetInput),
      h('div', { class: 'section-title' }, S.rules),
      h('div', { class: 'group' }, switchRow(S.tieHangsRule, tieHangs, (v) => { tieHangs = v; })),
      startBtn,
    ),
  );
  drawNames(); syncTarget();
  return view;
}

function switchRow(text, checked, onChange) {
  const input = h('input', { type: 'checkbox', class: 'switch' });
  input.checked = checked;
  input.addEventListener('change', () => onChange(input.checked));
  const row = h('label', { class: 'switch-row' }, h('span', { class: 'grow' }, text), input);
  row.input = input;
  return row;
}

// ------------------------------------------------------------------ Game

function Play({ id }) {
  const game = findGame(id);
  if (!game) { setTimeout(() => go({ name: 'home' }, { replaceState: true })); return h('div'); }
  const res = results(game);
  const tot = sumTotals(res, game.names.length);
  const target = currentTarget(res, game.names.length, game.rules.target);
  const w = gameWinner(game.rounds, tot, target);
  const hanging = res[res.length - 1]?.hangingAfter || 0;
  const boltNow = res[res.length - 1]?.boltCounts || [];

  const editTarget = () => {
    const inp = h('input', { class: 'text-input', type: 'text', inputmode: 'numeric', pattern: '[0-9]*' });
    inp.value = String(game.rules.target);
    dialog({
      title: S.playTo, body: inp,
      actions: [{ label: S.cancel }, {
        label: S.save, bold: true,
        run: () => { const t = toInt(inp.value.replace(/\D/g, '')); if (t > 0) { replace({ ...game, rules: { ...game.rules, target: t } }); render(); } },
      }],
    });
    setTimeout(() => inp.focus(), 50);
  };
  const undo = () => dialog({
    title: S.undoLastQ,
    actions: [{ label: S.no }, { label: S.yes, bold: true, run: () => { replace({ ...game, rounds: game.rounds.slice(0, -1) }); render(); } }],
  });

  const totalsRow = h('div', { class: 'totals' }, game.names.map((name, i) => {
    const left = target - tot[i];
    const pct = Math.max(0, Math.min(1, tot[i] / target)) * 100;
    return h('div', { class: 'total-card' + (w === i ? ' winner' : '') },
      h('div', { class: 'tc-name' }, name),
      h('div', { class: 'tc-score' }, tot[i]),
      boltNow[i] > 0 ? badge(`B${boltNow[i]}`, true) : null,
      h('div', { class: 'progress' }, h('div', { class: 'bar', style: `width:${pct}%` })),
      h('div', { class: 'tc-left' }, left > 0 ? S.left(left) : '🏆'),
    );
  }));

  const rematch = () => {
    const g = { id: Date.now(), names: game.names, rules: game.rules, rounds: [] };
    update([...games, g]);
    go({ name: 'play', id: g.id }, { replaceState: true });
  };

  const rows = game.rounds.map((round, i) => {
    const r = res[i];
    const of = outOf(round);
    return h('div', { class: 'hand-row', onclick: () => go({ name: round.penalty ? 'penalty' : 'hand', id: game.id, index: i }) },
      h('div', { class: 'hr-num' }, h('div', {}, i + 1), multiplier(round) === 2 ? badge(S.tagDouble, false) : null, of != null ? h('div', { class: 'of' }, S.outOfShort(of)) : null),
      r.points.map((p, side) => {
        let tag = null;
        if (round.penalty) tag = p !== 0 ? S.tagPenalty : null;
        else if (r.outcome === 'MANUAL') tag = side === 0 ? S.tagManual : null;
        else if (round.taker === side) tag = { MADE: S.tagMade, INSIDE: S.tagInside, TIE: S.tagTie }[r.outcome] || null;
        const b = r.bolts[side];
        const combos = round.combos?.[side] || [];
        return h('div', { class: 'hr-cell' },
          h('div', { class: 'hr-pts' + (round.taker === side ? ' taker' : '') + (p < 0 ? ' neg' : '') }, p),
          tag ? badge(tag, r.outcome === 'INSIDE' || round.penalty) : null,
          r.releasedTo === side ? badge(S.tagHanging(r.releasedHanging), false) : null,
          b ? badge(b >= BOLTS_FOR_PENALTY ? `B${b}  -${BOLT_PENALTY}` : `B${b}`, true) : null,
          combos.length ? h('div', { class: 'combos-small' }, combos.map(S.combo).join(', ')) : null,
        );
      }),
    );
  });

  return h('div', { class: 'screen' },
    navBar({
      title: S.gameTo(target),
      back: () => go({ name: 'home' }),
      actions: [
        h('button', { class: 'nav-btn', onclick: editTarget }, S.target),
        game.rounds.length ? h('button', { class: 'nav-btn icon-only', onclick: undo, 'aria-label': S.undoLastQ }, icon('undo')) : null,
      ],
    }),
    h('main', { class: 'content play' },
      totalsRow,
      w != null ? h('div', { class: 'winner-card' },
        h('div', { class: 'won' }, S.won(game.names[w])),
        h('button', { class: 'primary-btn', onclick: rematch }, S.rematch)) : null,
      w == null && Math.max(...tot) >= target ? h('div', { class: 'warn-text' }, S.levelAboveTarget)
        : w == null && target > game.rules.target ? h('div', { class: 'warn-text' }, S.extendedTarget(game.rules.target - 1, target)) : null,
      hanging > 0 ? h('div', { class: 'hang-text' }, S.hangingInfo(hanging)) : null,
      h('div', { class: 'table' },
        h('div', { class: 'table-head' }, h('div', { class: 'hr-num' }, '#'), game.names.map((n) => h('div', { class: 'hr-cell' }, n))),
        game.rounds.length === 0 ? h('div', { class: 'empty small' }, S.emptyHands) : rows,
      ),
    ),
    w == null ? hidingFab(h('div', { class: 'fab-stack' },
      h('button', { class: 'fab secondary', onclick: () => go({ name: 'penalty', id: game.id, index: null }) }, icon('warn'), S.penalty),
      h('button', { class: 'fab', onclick: () => go({ name: 'hand', id: game.id, index: null }) }, icon('plus'), S.newHand),
    )) : null,
  );
}

// Example cards for each combination, as shown on belot.md/reguli: overlapping cards, rank over suit.
const C = (ranks, suit) => ranks.map((r) => [r, suit]);
const FOUR = (r) => [[r, '♦'], [r, '♥'], [r, '♣'], [r, '♠']];
const COMBO_CARDS = {
  BELOT: [['Q', '♥'], ['K', '♥']],
  TERTA: C(['9', '10', 'J'], '♣'),
  CINQUANTE: C(['9', '10', 'J', 'Q'], '♠'),
  SUTA: C(['9', '10', 'J', 'Q', 'K'], '♦'),
  CAREU: FOUR('A'),
  CAREU_9: FOUR('9'),
  CAREU_J: FOUR('J'),
  ALL_TRUMPS: C(['7', '8', '9', '10', 'J', 'Q', 'K', 'A'], '♥'),
  FOUR_8: FOUR('8'),
  FOUR_7: FOUR('7'),
};
function comboCards(c) {
  const cards = COMBO_CARDS[c];
  return h('span', { class: 'fan' + (cards.length > 5 ? ' tight' : ''), 'aria-hidden': 'true' },
    cards.map(([r, s], k) => h('span', { class: 'pc' + (s === '♥' || s === '♦' ? ' red' : '') },
      h('b', {}, r), h('i', {}, s), k === cards.length - 1 ? h('u', {}, s) : null)));
}
/** One row like on belot.md: cards, bold name, grey description, yellow points or effect. */
function comboRow(c, { onClick, trailing }) {
  const info = COMBOS[c];
  return h(onClick ? 'button' : 'div', { class: 'combo-row', onclick: onClick },
    h('span', { class: 'cr-cards' }, comboCards(c)),
    h('span', { class: 'cr-text' },
      h('span', { class: 'cr-name' }, S.combo(c), info.effect ? h('span', { class: 'pill' }, S.onlyFor4) : null),
      info.desc ? h('span', { class: 'cr-desc' }, S.tr(info.desc)) : null,
      h('span', { class: 'cr-pts' }, info.effect ? S.tr(info.effect) : S.points(info.value))),
    trailing || null);
}
/** Bottom sheet listing every combination to pick from. */
function comboPicker(title, fourPlayers, onPick) {
  const close = () => { overlay.classList.add('closing'); setTimeout(() => overlay.remove(), 200); };
  const overlay = h('div', { class: 'overlay sheet-overlay', onclick: (e) => { if (e.target === overlay) close(); } },
    h('div', { class: 'sheet', role: 'dialog' },
      h('div', { class: 'sheet-head' }, h('span', { class: 'grow' }, title), h('button', { class: 'sheet-close', onclick: close, 'aria-label': S.cancel }, '✕')),
      h('div', { class: 'combo-list sheet-list' },
        COMBO_KEYS.filter((c) => fourPlayers || !COMBOS[c].effect).map((c) => comboRow(c, {
          onClick: () => { onPick(c); close(); }, trailing: h('span', { class: 'cr-add' }, '+'),
        }))),
    ));
  document.body.append(overlay);
}

function badge(text, error) {
  return h('span', { class: 'badge' + (error ? ' err' : '') }, text);
}

// ------------------------------------------------------------------ Hand entry

function HandEntry({ id, index }) {
  const game = findGame(id);
  if (!game) { setTimeout(() => go({ name: 'home' }, { replaceState: true })); return h('div'); }
  const existing = index != null ? game.rounds[index] : null;
  const n = game.names.length;
  const initialCards = existing?.cards || existing?.points;
  const typed = Array.from({ length: n }, (_, i) => (initialCards?.[i] != null ? String(initialCards[i]) : ''));
  const touched = Array.from({ length: n }, () => existing != null);
  const combos = Array.from({ length: n }, (_, i) => [...(existing?.combos?.[i] || [])]);
  let taker = existing?.taker ?? null;
  let manualOn = existing?.manual != null;
  let doubled = !!existing?.doubled;
  let boltChoice = existing?.bolts ? [...existing.bolts] : null;
  const manual = (existing?.manual || new Array(n).fill(0)).map(String);

  const currentRound = () => handFrom(
    typed.map(toInt), combos.map((c) => [...c]), taker,
    manualOn ? manual.map(toInt) : null, boltChoice ? [...boltChoice] : null, doubled,
  );
  const previewOf = (round) => {
    const upTo = index != null ? [...game.rounds.slice(0, index), round] : [...game.rounds, round];
    return scoreGame(upTo, game.rules).at(-1);
  };

  // --- pieces that refresh as the user types
  const takerChips = h('div', { class: 'chip-row' });
  const sideCards = [];
  const cardSumEl = h('div', { class: 'sum-line' });
  const outOfEl = h('div', { class: 'outof-card' });
  const boltChips = h('div', { class: 'chip-row' });
  const boltInfo = h('div', { class: 'bolt-info' });
  const resultText = h('div', { class: 'result-text' });
  const resultCards = h('div', { class: 'result-cards' });
  const specialInfo = h('div', { class: 'special-info' });
  const saveBtn = h('button', { class: 'primary-btn' });
  const manualBox = h('div', { class: 'manual-row' });
  const doubleHelp = h('div', { class: 'hint-small' }, S.doubleHelp);
  const doubleSwitch = switchRow(S.playDouble, doubled, (on) => { doubled = on; refresh(); });

  function onCardsTyped(i, v) {
    typed[i] = v;
    if (n === 2) { touched[i] = true; touched[1 - i] = false; } else { touched[i] = v !== '' && v !== '-'; }
    const filled = autoFillCards(typed.map((t, j) => (touched[j] ? toInt(t) : null)));
    if (filled) filled.forEach((c, j) => { if (!touched[j]) { typed[j] = String(c); sideCards[j].field.set(typed[j]); } });
    refresh();
  }

  game.names.forEach((name, i) => {
    const titleEl = h('div', { class: 'side-name' });
    const totalEl = h('div', { class: 'side-total' });
    const field = numberField({ value: typed[i], maxDigits: 3, big: true, label: S.cardPoints, onChange: (v) => onCardsTyped(i, v) });
    const chosen = h('div', { class: 'combo-list chosen' });
    const addBtn = h('button', { class: 'add-combo', onclick: () => comboPicker(`${S.addCombination}: ${name}`, n === 2, (c) => { combos[i].push(c); refresh(); }) }, icon('plus'), S.addCombination);
    const card = h('div', { class: 'card side-card' },
      h('div', { class: 'side-head' }, titleEl, totalEl),
      field,
      h('div', { class: 'label' }, S.combinations),
      chosen, addBtn);
    sideCards.push({ card, titleEl, totalEl, field, chosen });
  });

  function refresh() {
    const round = currentRound();
    const preview = previewOf(round);

    takerChips.innerHTML = '';
    [...game.names.map((nm, i) => [nm, i]), [S.nobody, null]].forEach(([nm, i]) => {
      takerChips.append(h('button', { class: 'chip' + (taker === i ? ' on' : ''), onclick: () => { taker = i; refresh(); } }, nm));
    });

    sideCards.forEach((sc, i) => {
      sc.titleEl.textContent = game.names[i] + (taker === i ? ' ★' : '');
      sc.totalEl.textContent = S.total(round.points[i]);
      sc.card.classList.toggle('is-taker', taker === i);
      sc.chosen.innerHTML = '';
      combos[i].forEach((c, k) => sc.chosen.append(comboRow(c, {
        trailing: h('button', { class: 'cr-remove', 'aria-label': S.delete, onclick: () => { combos[i].splice(k, 1); refresh(); } }, '✕'),
      })));
      sc.chosen.hidden = combos[i].length === 0;
    });

    const cardSum = typed.reduce((s, t) => s + toInt(t), 0);
    const ok = cardSum === HAND_POINTS;
    cardSumEl.textContent = S.cardSum(cardSum, HAND_POINTS) + (ok ? ' ✓' : '');
    cardSumEl.className = 'sum-line ' + (ok ? 'ok' : 'bad');
    const comboSum = countedCombos(combos).flat().reduce((s, c) => s + COMBOS[c].value, 0);
    outOfEl.textContent = S.playedOutOf(HAND_POINTS + comboSum, comboSum);

    const effective = boltSides(round, preview.outcome);
    boltChips.innerHTML = '';
    game.names.forEach((nm, i) => boltChips.append(h('button', {
      class: 'chip' + (effective.includes(i) ? ' on danger' : ''),
      onclick: () => { boltChoice = effective.includes(i) ? effective.filter((x) => x !== i) : [...effective, i]; refresh(); },
    }, nm)));
    boltInfo.innerHTML = '';
    Object.entries(preview.bolts).forEach(([side, b]) => boltInfo.append(h('div', {}, S.boltInfo(game.names[side], b))));

    const all = combos.flat();
    const allTrumpsSide = combos.findIndex((c) => c.includes('ALL_TRUMPS'));
    const redeal = all.includes('FOUR_7');
    specialInfo.innerHTML = '';
    if (allTrumpsSide >= 0) specialInfo.append(h('div', { class: 'win-info' }, S.instantWinInfo(game.names[allTrumpsSide])));
    if (redeal) specialInfo.append(h('div', { class: 'warn-text' }, S.redealInfo));
    saveBtn.textContent = redeal ? S.redeal : S.saveHand;
    saveBtn.classList.toggle('danger', redeal);
    saveBtn.onclick = redeal ? () => history.back() : save;

    doubleHelp.hidden = !doubled;
    resultText.hidden = manualOn; resultCards.hidden = manualOn; manualBox.hidden = !manualOn;
    if (!manualOn) {
      const t = taker;
      resultText.textContent = t == null || preview.outcome === 'NO_TAKER' ? S.resNoTaker
        : preview.outcome === 'MADE' ? S.resMade(game.names[t], round.points[t], Math.max(...round.points.filter((_, k) => k !== t)))
          : preview.outcome === 'INSIDE' ? S.resInside(
            game.names[t], round.points[t],
            preview.insideTo.map((k) => game.names[k]).join(S.and), round.points[preview.insideTo[0]],
            round.points[t] + preview.insideTo.reduce((s, k) => s + round.points[k], 0))
            : S.resTie(game.names[t]);
      if (multiplier(round) === 2) resultText.textContent += '\n' + S.resDoubled;
      resultCards.innerHTML = '';
      preview.points.forEach((p, i) => resultCards.append(h('div', { class: 'result-card' },
        h('div', { class: 'rc-name' }, game.names[i]), h('div', { class: 'rc-pts' }, p >= 0 ? `+${p}` : p))));
    }
  }

  function drawManual() {
    manualBox.innerHTML = '';
    manual.forEach((v, i) => manualBox.append(numberField({ value: v, maxDigits: 5, label: game.names[i], onChange: (x) => { manual[i] = x; } })));
  }
  const manualSwitch = switchRow(S.manualEntry, manualOn, (on) => {
    if (on) previewOf(currentRound()).points.forEach((p, i) => { manual[i] = String(p); });
    manualOn = on; drawManual(); refresh();
  });
  drawManual();

  const save = () => {
    const round = currentRound();
    const rounds = [...game.rounds];
    if (index == null) rounds.push(round); else rounds[index] = round;
    replace({ ...game, rounds });
    history.back();
  };
  const del = () => dialog({
    title: S.deleteHand + '?',
    actions: [{ label: S.cancel }, { label: S.delete, danger: true, bold: true, run: () => { replace({ ...game, rounds: game.rounds.filter((_, k) => k !== index) }); history.back(); } }],
  });

  refresh();
  return h('div', { class: 'screen' },
    navBar({
      title: S.hand((index ?? game.rounds.length) + 1),
      back: () => history.back(),
      actions: index != null ? h('button', { class: 'nav-btn icon-only danger', onclick: del, 'aria-label': S.deleteHand }, icon('trash')) : null,
    }),
    h('main', { class: 'content form' },
      h('div', { class: 'section-title' }, S.whoTook), takerChips,
      h('div', { class: 'group' }, doubleSwitch), doubleHelp,
      sideCards.map((s) => s.card),
      cardSumEl, outOfEl,
      h('div', { class: 'section-title' }, S.bolt), boltChips,
      h('div', { class: 'hint-small' }, S.boltHelp), boltInfo,
      h('div', { class: 'section-title' }, S.result), resultText, resultCards,
      h('div', { class: 'group' }, manualSwitch), manualBox,
      specialInfo,
      saveBtn,
    ),
  );
}

// ------------------------------------------------------------------ Penalty

function Penalty({ id, index }) {
  const game = findGame(id);
  if (!game) { setTimeout(() => go({ name: 'home' }, { replaceState: true })); return h('div'); }
  const existing = index != null ? game.rounds[index] : null;
  const values = game.names.map((_, i) => (existing?.points?.[i] ? String(existing.points[i]) : ''));
  const fields = game.names.map((name, i) => numberField({
    value: values[i], maxDigits: 4, big: true, placeholder: '0', label: name, onChange: (v) => { values[i] = v; },
  }));
  const quick = [-10, -20].map((v) => h('button', {
    class: 'chip', onclick: () => {
      let i = values.findIndex((x) => x === ''); if (i < 0) i = 0;
      values[i] = String(v); fields[i].set(values[i]);
    },
  }, String(v)));
  const save = () => {
    const round = penaltyHand(values.map(toInt));
    const rounds = [...game.rounds];
    if (index == null) rounds.push(round); else rounds[index] = round;
    replace({ ...game, rounds });
    history.back();
  };
  const del = () => dialog({
    title: S.deleteHand + '?',
    actions: [{ label: S.cancel }, { label: S.delete, danger: true, bold: true, run: () => { replace({ ...game, rounds: game.rounds.filter((_, k) => k !== index) }); history.back(); } }],
  });
  return h('div', { class: 'screen' },
    navBar({
      title: S.penalty, back: () => history.back(),
      actions: index != null ? h('button', { class: 'nav-btn icon-only danger', onclick: del, 'aria-label': S.deleteHand }, icon('trash')) : null,
    }),
    h('main', { class: 'content form' },
      h('p', { class: 'help' }, S.penaltyHelp),
      h('div', { class: 'card' }, fields),
      h('div', { class: 'chip-row' }, quick),
      h('button', { class: 'primary-btn', onclick: save }, S.save),
    ),
  );
}

// ------------------------------------------------------------------ start

const lastOpen = games[games.length - 1];
history.replaceState({ name: 'home' }, '');
if (lastOpen && winnerOf(lastOpen) == null) go({ name: 'play', id: lastOpen.id });
else { screen = { name: 'home' }; render(); }

if ('serviceWorker' in navigator && location.protocol !== 'file:') {
  navigator.serviceWorker.register('./sw.js').catch(() => {});
}
