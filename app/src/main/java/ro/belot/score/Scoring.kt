package ro.belot.score

/**
 * Pure scoring logic for Moldovan Belot. No Android code here, so it can be unit tested on the JVM.
 *
 * A "side" is a player (3-player game) or a team (4-player game).
 * For each hand the players type each side's total for that hand (cards + declarations + belot).
 */

/** Points in one hand's cards (162 card points, divided by 10). */
const val HAND_POINTS = 16

/** Text in the three app languages. */
data class Tr(val ro: String, val en: String, val ru: String) {
    fun get(lang: String) = when (lang) { "en" -> en; "ru" -> ru; else -> ro }
}

/**
 * Combinations (declarations), as listed on belot.md/reguli. [value] is in game points
 * (the site's points divided by 10). Specials are only played with 4 players.
 */
enum class Combo(
    val value: Int,
    val title: Tr,
    val description: Tr? = null,
    /** For specials: what happens, shown instead of points. */
    val effect: Tr? = null,
) {
    BELOT(2, Tr("Bella", "Bella", "Белла"), Tr("Q și K de coz", "Q and K of trumps", "Q и K козырей")),
    TERTA(2, Tr("Tărț", "Tierce", "Терц"), Tr("3 cărți la rând", "3 in a row", "3 карты подряд")),
    CINQUANTE(5, Tr("Jumate de sută", "Fifty", "Полсотни"), Tr("4 cărți la rând", "4 in a row", "4 карты подряд")),
    SUTA(10, Tr("O sută", "Hundred", "Сотня"), Tr("5 cărți la rând", "5 in a row", "5 карт подряд")),
    CAREU(
        10, Tr("Patru de Q, K, 10 sau A", "Four Q, K, 10 or A", "Четыре Q, K, 10 или A"),
        Tr("4 cărți de același fel", "4 of the same rank", "4 карты одного достоинства"),
    ),
    CAREU_9(15, Tr("Patru de 9", "Four 9s", "Четыре девятки")),
    CAREU_J(20, Tr("Patru de J", "Four jacks", "Четыре валета")),
    ALL_TRUMPS(
        0, Tr("Combinația Belot", "Belot combination", "Комбинация Белот"),
        Tr("toate cele 8 cărți sunt de coz", "all 8 cards are trumps", "все 8 карт козырные"),
        Tr("câștig instant", "instant win", "мгновенная победа"),
    ),
    FOUR_8(
        0, Tr("Patru de 8", "Four 8s", "Четыре восьмёрки"), null,
        Tr("anulează combinațiile tuturor, în afară de Bella", "cancels everyone's combinations except Bella", "отменяет комбинации всех, кроме Беллы"),
    ),
    FOUR_7(
        0, Tr("Patru de 7", "Four 7s", "Четыре семёрки"), null,
        Tr("runda se anulează, cărțile se împart din nou", "the hand is cancelled and dealt again", "раздача отменяется, карты сдаются заново"),
    );

    val special: Boolean get() = effect != null
}

/** With Patru de 8 in a hand, every combination except Bella is cancelled. */
fun countedCombos(combos: List<List<Combo>>): List<List<Combo>> =
    if (combos.flatten().contains(Combo.FOUR_8)) combos.map { side -> side.filter { it == Combo.BELOT } } else combos

data class Rules(
    val target: Int = 101,
    /** On a tie, the taker's points are held and go to the winner of the next hand. */
    val tieHangs: Boolean = true,
)

enum class Outcome { NO_TAKER, MADE, INSIDE, TIE, MANUAL }

data class Round(
    /** Each side's total for the hand, as typed. */
    val points: List<Int>,
    /** Index of the side that took the contract, or null. */
    val taker: Int?,
    /** If set, these scores are written as-is, with no rules applied. */
    val manual: List<Int>? = null,
    /** Card points each side took (they add up to 16), kept for the history. */
    val cards: List<Int>? = null,
    /** Combinations each side declared, kept for the history. */
    val combos: List<List<Combo>> = emptyList(),
    /** A penalty for a mistake (e.g. -10 and 0): written as typed, no rules, no 16 auto-fill. */
    val penalty: Boolean = false,
    /** Sides given a bolt this hand. Null = automatic (the taker gets one when they fall inside). */
    val bolts: List<Int>? = null,
    /** The taker chose to play double: every point of the hand counts twice. */
    val doubled: Boolean = false,
) {
    /** 2 for a double hand, else 1. Typed-in scores and penalties are never doubled. */
    val multiplier: Int get() = if (doubled && manual == null) 2 else 1

    /** What the hand was played out of: 16 plus every combination declared. Null for typed-in scores. */
    val outOf: Int?
        get() = if (cards == null || manual != null) null else HAND_POINTS + countedCombos(combos).flatten().sumOf { it.value }
}

fun penaltyHand(points: List<Int>) = Round(points = points, taker = null, manual = points, penalty = true)

/** Builds a hand from card points and combinations: each side's total is cards + combinations. */
fun handFrom(
    cards: List<Int>,
    combos: List<List<Combo>>,
    taker: Int?,
    manual: List<Int>? = null,
    bolts: List<Int>? = null,
    doubled: Boolean = false,
) = Round(
    bolts = bolts,
    doubled = doubled,
    points = countedCombos(combos).let { counted ->
        cards.indices.map { i -> cards[i] + (counted.getOrNull(i)?.sumOf { it.value } ?: 0) }
    },
    taker = taker,
    manual = manual,
    cards = cards,
    combos = combos,
)

/**
 * Fills in the one side the user hasn't typed so the cards add up to 16.
 * Returns null when there isn't exactly one side left to fill.
 */
fun autoFillCards(typed: List<Int?>, total: Int = HAND_POINTS): List<Int>? {
    val missing = typed.indices.filter { typed[it] == null }
    if (missing.size != 1) return null
    val rest = total - typed.filterNotNull().sum()
    return typed.map { it ?: rest }
}

data class RoundResult(
    val outcome: Outcome,
    /** Points each side gets from this hand (including held points released into it). */
    val points: List<Int>,
    /** Points still held after this hand (to be given to a later hand's winner). */
    val hangingAfter: Int,
    /** Held points from earlier hands that this hand released, and to whom. */
    val releasedHanging: Int = 0,
    val releasedTo: Int? = null,
    /** Side that received the taker's points when the taker fell inside. */
    val insideTo: List<Int> = emptyList(),
    /** Bolts given this hand: side -> its bolt number (1, 2 or 3; on 3 the side loses 10 and starts over). */
    val bolts: Map<Int, Int> = emptyMap(),
    /** Each side's bolt count after this hand (0, 1 or 2). */
    val boltCounts: List<Int> = emptyList(),
)

const val BOLTS_FOR_PENALTY = 3
const val BOLT_PENALTY = 10

/** Which sides get a bolt in this hand: the explicit choice, or the taker when they fell inside. */
fun boltSides(round: Round, outcome: Outcome): List<Int> =
    round.bolts ?: if (outcome == Outcome.INSIDE && round.taker != null) listOf(round.taker) else emptyList()

data class HandScore(val outcome: Outcome, val points: List<Int>, val insideTo: List<Int> = emptyList())

/**
 * Works out outcome and points for one hand, before any held (tie) points are applied.
 * In a double hand every point is counted twice (also what the taker loses when they fall inside).
 */
fun scoreHand(round: Round, rules: Rules): HandScore {
    val hand = scoreHandOnce(round, rules)
    val m = round.multiplier
    return if (m == 1) hand else hand.copy(points = hand.points.map { it * m })
}

private fun scoreHandOnce(round: Round, rules: Rules): HandScore {
    round.manual?.let { return HandScore(Outcome.MANUAL, it) }
    val totals = round.points
    val taker = round.taker ?: return HandScore(Outcome.NO_TAKER, totals)

    val takerTotal = totals[taker]
    val opponents = totals.indices.filter { it != taker }
    val bestOpponent = opponents.maxOf { totals[it] }

    return when {
        takerTotal > bestOpponent -> HandScore(Outcome.MADE, totals)
        takerTotal == bestOpponent && rules.tieHangs -> {
            // Taker scores nothing now; their points are held. Opponents keep theirs.
            HandScore(Outcome.TIE, totals.toMutableList().also { it[taker] = 0 })
        }
        else -> {
            // Fell inside: the taker's points go to the opponent with the most points.
            // (If two opponents are level at the top, they split it; an odd point goes to the first.)
            val best = opponents.filter { totals[it] == bestOpponent }
            val pts = totals.toMutableList()
            pts[taker] = 0
            val share = takerTotal / best.size
            var rest = takerTotal - share * best.size
            best.forEach { o ->
                pts[o] += share + if (rest > 0) 1 else 0
                if (rest > 0) rest--
            }
            HandScore(Outcome.INSIDE, pts, best)
        }
    }
}

/** Scores all hands in order, applying held (tie) points. */
fun scoreGame(rounds: List<Round>, rules: Rules): List<RoundResult> {
    var hanging = 0
    val boltCount = MutableList(rounds.firstOrNull()?.points?.size ?: 0) { 0 }
    return rounds.map { round ->
        val hand = scoreHand(round, rules)
        val pts = hand.points.toMutableList()
        var released = 0
        var releasedTo: Int? = null
        if (hanging > 0 && hand.outcome != Outcome.TIE && hand.outcome != Outcome.MANUAL) {
            val max = pts.max()
            val leaders = pts.indices.filter { pts[it] == max }
            if (leaders.size == 1) {
                pts[leaders[0]] += hanging
                released = hanging
                releasedTo = leaders[0]
                hanging = 0
            }
        }
        if (hand.outcome == Outcome.TIE) hanging += round.points[round.taker!!] * round.multiplier
        val bolts = mutableMapOf<Int, Int>()
        boltSides(round, hand.outcome).filter { it in boltCount.indices }.forEach { side ->
            boltCount[side] += 1
            bolts[side] = boltCount[side]
            if (boltCount[side] >= BOLTS_FOR_PENALTY) {
                pts[side] -= BOLT_PENALTY
                boltCount[side] = 0
            }
        }
        RoundResult(hand.outcome, pts, hanging, released, releasedTo, hand.insideTo, bolts, boltCount.toList())
    }
}

fun totals(results: List<RoundResult>, sides: Int): List<Int> =
    (0 until sides).map { i -> results.sumOf { it.points[i] } }

/** The side that showed Combinația Belot wins the game at once (first time it happens). */
fun instantWinner(rounds: List<Round>): Int? {
    for (r in rounds) {
        val side = r.combos.indexOfFirst { Combo.ALL_TRUMPS in it }
        if (side >= 0 && r.manual == null) return side
    }
    return null
}

fun gameWinner(rounds: List<Round>, totals: List<Int>, target: Int): Int? =
    instantWinner(rounds) ?: winner(totals, target)

/** How far the game goes past the target when the leaders are level above it (101 -> 151). */
const val TIE_EXTENSION = 50

/**
 * The target the game is played to now. If after any hand the leaders were level at or above
 * the target (e.g. both teams over 100 with the same score), the game goes on to target + 50 (151).
 */
fun currentTarget(results: List<RoundResult>, sides: Int, target: Int): Int {
    val running = MutableList(sides) { 0 }
    for (r in results) {
        r.points.forEachIndexed { i, p -> if (i < sides) running[i] += p }
        val max = running.maxOrNull() ?: return target
        if (max >= target && running.count { it == max } >= 2) return target + TIE_EXTENSION
    }
    return target
}

/** Winner: highest score at or above the target. Null if nobody reached it yet, or the leaders are level. */
fun winner(totals: List<Int>, target: Int): Int? {
    val max = totals.maxOrNull() ?: return null
    if (max < target) return null
    return totals.indices.filter { totals[it] == max }.singleOrNull()
}
