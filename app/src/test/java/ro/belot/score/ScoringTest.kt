package ro.belot.score

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScoringTest {
    private val rules = Rules()

    @Test
    fun takerMakesIt_pointsAsTyped() {
        val r = scoreGame(listOf(Round(listOf(10, 6), taker = 0)), rules).single()
        assertEquals(Outcome.MADE, r.outcome)
        assertEquals(listOf(10, 6), r.points)
    }

    @Test
    fun teamTakerFallsInside_allPointsToOtherTeam() {
        val r = scoreGame(listOf(Round(listOf(7, 11), taker = 0)), rules).single()
        assertEquals(Outcome.INSIDE, r.outcome)
        assertEquals(listOf(0, 18), r.points)
    }

    @Test
    fun threePlayers_insideGoesToHighestOpponent() {
        val r = scoreGame(listOf(Round(listOf(5, 4, 7), taker = 0)), rules).single()
        assertEquals(Outcome.INSIDE, r.outcome)
        assertEquals(listOf(0, 4, 12), r.points)
        assertEquals(listOf(2), r.insideTo)
    }

    @Test
    fun threePlayers_takerMustBeatEachOpponent() {
        // 6 is more than 5 and 5: made, even though the two others together have more.
        val r = scoreGame(listOf(Round(listOf(6, 5, 5), taker = 0)), rules).single()
        assertEquals(Outcome.MADE, r.outcome)
    }

    @Test
    fun threePlayers_levelOpponentsSplit() {
        val r = scoreGame(listOf(Round(listOf(3, 6, 6), taker = 0)), rules).single()
        assertEquals(listOf(0, 8, 7), r.points)
    }

    @Test
    fun tie_pointsHangUntilNextHandWinner() {
        val res = scoreGame(
            listOf(
                Round(listOf(8, 8), taker = 0),
                Round(listOf(5, 11), taker = 1),
            ),
            rules,
        )
        assertEquals(Outcome.TIE, res[0].outcome)
        assertEquals(listOf(0, 8), res[0].points)
        assertEquals(8, res[0].hangingAfter)
        assertEquals(listOf(5, 19), res[1].points)
        assertEquals(0, res[1].hangingAfter)
        assertEquals(listOf(5, 27), totals(res, 2))
    }

    @Test
    fun tieWithoutHangingRule_isInside() {
        val r = scoreGame(listOf(Round(listOf(8, 8), taker = 0)), rules.copy(tieHangs = false)).single()
        assertEquals(Outcome.INSIDE, r.outcome)
        assertEquals(listOf(0, 16), r.points)
    }

    @Test
    fun negativePointsCount() {
        val r = scoreGame(listOf(Round(listOf(-2, 18), taker = 1)), rules).single()
        assertEquals(listOf(-2, 18), r.points)
    }

    @Test
    fun manualScoreIsUsedAsIs() {
        val r = scoreGame(listOf(Round(listOf(1, 2), taker = 0, manual = listOf(20, 0))), rules).single()
        assertEquals(listOf(20, 0), r.points)
    }

    @Test
    fun winner_at101OrAbove_highestWins() {
        assertNull(winner(listOf(100, 99), 101))
        assertEquals(0, winner(listOf(101, 60), 101))
        assertEquals(1, winner(listOf(105, 110, 20), 101))
        assertNull(winner(listOf(105, 105), 101))
    }

    @Test
    fun autoFill_twoTeams_restOf16() {
        assertEquals(listOf(10, 6), autoFillCards(listOf(10, null)))
        assertEquals(listOf(5, 4, 7), autoFillCards(listOf(5, 4, null)))
        assertNull(autoFillCards(listOf(5, null, null)))
        assertEquals(listOf(-2, 18), autoFillCards(listOf(-2, null)))
    }

    @Test
    fun handFrom_addsCombinationsToCards() {
        val r = handFrom(listOf(9, 7), listOf(listOf(Combo.TERTA, Combo.BELOT), listOf(Combo.SUTA)), taker = 0)
        assertEquals(listOf(13, 17), r.points)
        // Taker has 13 vs 17: inside, all 30 go to the other team.
        assertEquals(listOf(0, 30), scoreGame(listOf(r), rules).single().points)
    }

    @Test
    fun penalty_writtenAsTyped() {
        val res = scoreGame(listOf(Round(listOf(8, 8), taker = 0), penaltyHand(listOf(-10, 0))), rules)
        assertEquals(listOf(-10, 0), res[1].points)
        // A penalty doesn't release held (tie) points.
        assertEquals(8, res[1].hangingAfter)
    }

    @Test
    fun outOf_is16PlusAllCombinations() {
        val r = handFrom(listOf(9, 7), listOf(listOf(Combo.TERTA), listOf(Combo.CINQUANTE)), taker = 0)
        assertEquals(23, r.outOf)
        assertNull(penaltyHand(listOf(-10, 0)).outOf)
    }

    @Test
    fun bolts_thirdBoltCostsTenAndResets() {
        val inside = Round(listOf(5, 11), taker = 0)
        val res = scoreGame(listOf(inside, inside, Round(listOf(10, 6), taker = 0), inside, inside), rules)
        assertEquals(mapOf(0 to 1), res[0].bolts)
        assertEquals(mapOf(0 to 2), res[1].bolts)
        assertEquals(emptyMap<Int, Int>(), res[2].bolts)
        assertEquals(mapOf(0 to 3), res[3].bolts)
        assertEquals(listOf(-10, 16), res[3].points)
        assertEquals(listOf(0, 0), res[3].boltCounts)
        assertEquals(listOf(1, 0), res[4].boltCounts)
    }

    @Test
    fun bolts_manualChoiceOverridesAutomatic() {
        val r = scoreGame(listOf(Round(listOf(5, 11), taker = 0, bolts = listOf(1))), rules).single()
        assertEquals(mapOf(1 to 1), r.bolts)
        val none = scoreGame(listOf(Round(listOf(5, 11), taker = 0, bolts = emptyList())), rules).single()
        assertEquals(emptyMap<Int, Int>(), none.bolts)
    }

    @Test
    fun fourEights_cancelAllCombinationsExceptBella() {
        val r = handFrom(
            listOf(9, 7),
            listOf(listOf(Combo.SUTA, Combo.BELOT), listOf(Combo.FOUR_8, Combo.TERTA)),
            taker = 0,
        )
        assertEquals(listOf(11, 7), r.points)
        assertEquals(18, r.outOf)
    }

    @Test
    fun allTrumps_winsTheGameAtOnce() {
        val r = handFrom(listOf(16, 0), listOf(listOf(Combo.ALL_TRUMPS), emptyList()), taker = 0)
        assertEquals(0, gameWinner(listOf(r), listOf(16, 0), 101))
        assertNull(gameWinner(listOf(Round(listOf(16, 0), taker = 0)), listOf(16, 0), 101))
    }

    @Test
    fun takerWithLessIncludingCombos_getsBolt_otherTeamTakesAll() {
        // Team 1 played: 9 card points + Tierce (2) = 11. Team 2: 7 card points + Fifty (5) = 12.
        val hand = handFrom(listOf(9, 7), listOf(listOf(Combo.TERTA), listOf(Combo.CINQUANTE)), taker = 0)
        val r = scoreGame(listOf(hand), rules).single()
        assertEquals(Outcome.INSIDE, r.outcome)
        assertEquals(listOf(0, 23), r.points)
        assertEquals(mapOf(0 to 1), r.bolts)
    }

    @Test
    fun doubleHand_madeIt_allPointsDoubled() {
        val r = scoreGame(listOf(Round(listOf(10, 6), taker = 0, doubled = true)), rules).single()
        assertEquals(Outcome.MADE, r.outcome)
        assertEquals(listOf(20, 12), r.points)
    }

    @Test
    fun doubleHand_takerWithLess_getsBolt_otherTeamTakesAllDoubled() {
        val hand = handFrom(listOf(9, 7), listOf(listOf(Combo.TERTA), listOf(Combo.CINQUANTE)), taker = 0, doubled = true)
        val r = scoreGame(listOf(hand), rules).single()
        assertEquals(Outcome.INSIDE, r.outcome)
        assertEquals(listOf(0, 46), r.points)
        assertEquals(mapOf(0 to 1), r.bolts)
    }

    @Test
    fun doubleHand_tie_holdsDoubledPoints() {
        val r = scoreGame(listOf(Round(listOf(8, 8), taker = 0, doubled = true)), rules).single()
        assertEquals(listOf(0, 16), r.points)
        assertEquals(16, r.hangingAfter)
    }

    @Test
    fun manualHandIsNeverDoubled() {
        val r = scoreGame(listOf(Round(listOf(3, 4), taker = null, manual = listOf(3, 4), doubled = true)), rules).single()
        assertEquals(listOf(3, 4), r.points)
    }

    @Test
    fun levelAbove100_gameGoesTo151() {
        val rounds = listOf(Round(listOf(50, 50), taker = null, manual = listOf(105, 105)))
        val results = scoreGame(rounds, rules)
        assertEquals(151, currentTarget(results, 2, 101))
        assertNull(gameWinner(rounds, totals(results, 2), 151))
        // Later one side passes 101 but not 151: still no winner.
        val more = rounds + Round(listOf(16, 0), taker = 0, manual = listOf(16, 0))
        val r2 = scoreGame(more, rules)
        assertEquals(151, currentTarget(r2, 2, 101))
        assertNull(gameWinner(more, totals(r2, 2), 151))
    }

    @Test
    fun notLevel_targetStays101() {
        val rounds = listOf(Round(listOf(50, 50), taker = null, manual = listOf(110, 105)))
        val results = scoreGame(rounds, rules)
        assertEquals(101, currentTarget(results, 2, 101))
        assertEquals(0, gameWinner(rounds, totals(results, 2), 101))
    }

    @Test
    fun levelBelow100_targetStays101() {
        val results = scoreGame(listOf(Round(listOf(0, 0), taker = null, manual = listOf(90, 90))), rules)
        assertEquals(101, currentTarget(results, 2, 101))
    }
}
