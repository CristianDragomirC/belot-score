package ro.belot.score

/**
 * Pure scoring logic for Moldovan Belot. No Android code here, so it can be unit tested on the JVM.
 *
 * A "side" is a player (3-player game) or a team (4-player game).
 * For each hand the players type each side's total for that hand (cards + declarations + belot).
 */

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
)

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
)

data class HandScore(val outcome: Outcome, val points: List<Int>, val insideTo: List<Int> = emptyList())

/** Works out outcome and points for one hand, before any held (tie) points are applied. */
fun scoreHand(round: Round, rules: Rules): HandScore {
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
        if (hand.outcome == Outcome.TIE) hanging += round.points[round.taker!!]
        RoundResult(hand.outcome, pts, hanging, released, releasedTo, hand.insideTo)
    }
}

fun totals(results: List<RoundResult>, sides: Int): List<Int> =
    (0 until sides).map { i -> results.sumOf { it.points[i] } }

/** Winner: highest score at or above the target. Null if nobody reached it yet, or the leaders are level. */
fun winner(totals: List<Int>, target: Int): Int? {
    val max = totals.maxOrNull() ?: return null
    if (max < target) return null
    return totals.indices.filter { totals[it] == max }.singleOrNull()
}
