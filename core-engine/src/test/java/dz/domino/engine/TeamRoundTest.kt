package dz.domino.engine

import org.junit.Assert.*
import org.junit.Test

class TeamRoundTest {
    @Test fun customMatchTargetIsPreserved() {
        val game = TeamRound.newRound(targetScore = 275, random = kotlin.random.Random(3))
        assertEquals(275, game.targetScore)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsPipsOutsideDoubleSixRange() {
        Tile(0, 7)
    }

    @Test fun dealsSevenTilesToEachOfFourSeats() {
        val game = TeamRound.newRound(random = kotlin.random.Random(7))
        assertEquals(4, game.hands.size)
        assertTrue(game.hands.all { it.size == 7 })
        assertEquals(28, game.hands.flatten().distinct().size)
    }

    @Test fun partnersAreOppositeSeatsAndOnlyActiveSeatCanPlay() {
        val game = TeamRound.newRound(random = kotlin.random.Random(9))
        assertTrue(game.isTeamZero(0))
        assertTrue(game.isTeamZero(2))
        assertFalse(game.isTeamZero(1))
        assertFalse(game.isTeamZero(3))
        val tile = game.hands[1].first()
        val rejected = game.play(1, tile, BoardEnd.RIGHT)
        assertEquals(game.hands, rejected.hands)
        assertEquals(0, rejected.currentSeat)
    }

    @Test fun rejectsMismatchedTileAndAcceptsMatchingTileOnEitherEnd() {
        val game = TeamRound(
            mode = GameMode.BLOCK,
            hands = listOf(listOf(Tile(2, 5)), emptyList(), emptyList(), emptyList()),
            chain = listOf(Tile(1, 2), Tile(2, 4))
        )
        assertFalse(game.canPlayAtForTest(Tile(5, 6), BoardEnd.RIGHT))
        assertTrue(game.canPlayAtForTest(Tile(4, 6), BoardEnd.RIGHT))
        assertTrue(game.canPlayAtForTest(Tile(1, 6), BoardEnd.LEFT))
    }

    @Test fun fourConsecutivePassesEndRoundAsBlocked() {
        var game = TeamRound(
            mode = GameMode.BLOCK,
            hands = listOf(listOf(Tile(0, 0)), listOf(Tile(1, 1)),
                listOf(Tile(2, 2)), listOf(Tile(3, 3))),
            chain = listOf(Tile(4, 5))
        )
        repeat(4) { game = game.pass(game.currentSeat) }
        assertTrue(game.roundOver)
        assertTrue(game.message.contains("بلعة"))
    }

    @Test fun winningDoubleZeroAwardsFiftyBonus() {
        val game = TeamRound(
            mode = GameMode.BLOCK,
            hands = listOf(listOf(Tile(0, 0)), listOf(Tile(1, 2)),
                listOf(Tile(2, 3)), listOf(Tile(3, 4)))
        )
        val result = game.play(0, Tile(0, 0), BoardEnd.RIGHT)
        assertTrue(result.roundOver)
        assertEquals(50 + 3 + 7, result.teamZeroScore)
    }

    @Test fun winningDoubleSixAwardsOneHundredBonus() {
        val game = TeamRound(
            mode = GameMode.BLOCK,
            hands = listOf(listOf(Tile(6, 6)), listOf(Tile(1, 1)),
                listOf(Tile(1, 2)), listOf(Tile(2, 2)))
        )
        val result = game.play(0, Tile(6, 6), BoardEnd.RIGHT)
        assertTrue(result.roundOver)
        assertEquals(100 + 2 + 4, result.teamZeroScore)
    }

    @Test fun passingIsRejectedWhenAPlayableTileExists() {
        val game = TeamRound(
            mode = GameMode.BLOCK,
            hands = listOf(listOf(Tile(2, 4)), listOf(Tile(1, 1)),
                listOf(Tile(3, 3)), listOf(Tile(5, 5))),
            chain = listOf(Tile(1, 2))
        )
        val result = game.pass(0)
        assertEquals(0, result.currentSeat)
        assertEquals(0, result.consecutivePasses)
        assertTrue(result.message.contains("قابل للعب"))
    }

    @Test fun allThreesScoresExposedEndsOnEachMove() {
        val game = TeamRound(
            mode = GameMode.ALL_THREES,
            hands = listOf(listOf(Tile(2, 3)), emptyList(), emptyList(), emptyList()),
            chain = listOf(Tile(0, 1), Tile(1, 2))
        )
        val result = game.play(0, Tile(2, 3), BoardEnd.RIGHT)
        assertEquals(3, result.teamZeroScore)
    }

    @Test fun allFivesScoresExposedEndsOnEachMove() {
        val game = TeamRound(
            mode = GameMode.ALL_FIVES,
            hands = listOf(listOf(Tile(3, 4)), emptyList(), emptyList(), emptyList()),
            chain = listOf(Tile(1, 2), Tile(2, 3))
        )
        val result = game.play(0, Tile(3, 4), BoardEnd.RIGHT)
        assertEquals(5, result.teamZeroScore)
    }

    @Test fun configurableTargetEndsMatch() {
        val game = TeamRound(
            mode = GameMode.BLOCK,
            hands = listOf(listOf(Tile(6, 6)), listOf(Tile(1, 1)),
                listOf(Tile(1, 2)), listOf(Tile(2, 2))),
            teamZeroScore = 90, targetScore = 100
        )
        val result = game.play(0, Tile(6, 6), BoardEnd.RIGHT)
        assertTrue(result.matchOver)
    }

    @Test fun computerPrefersImmediateAllFivesScoreOverOneExtraPip() {
        val game = TeamRound(
            mode = GameMode.ALL_FIVES,
            hands = listOf(emptyList(), listOf(Tile(2, 4), Tile(1, 6)), emptyList(), emptyList()),
            chain = listOf(Tile(1, 2)),
            currentSeat = 1
        )
        val result = game.playComputerTurn()
        assertEquals(listOf(Tile(1, 2), Tile(2, 4)), result.chain)
        assertEquals(5, result.teamOneScore)
    }

    @Test fun computerPassesWhenItHasNoLegalMove() {
        val game = TeamRound(
            mode = GameMode.BLOCK,
            hands = listOf(emptyList(), listOf(Tile(3, 4)), emptyList(), emptyList()),
            chain = listOf(Tile(1, 2)),
            currentSeat = 1
        )
        val result = game.playComputerTurn()
        assertEquals(2, result.currentSeat)
        assertEquals(1, result.consecutivePasses)
        assertTrue(result.message.contains("فايت"))
    }

    @Test fun invalidSeatCannotMutateRoundOrCrash() {
        val game = TeamRound(
            mode = GameMode.BLOCK,
            hands = listOf(listOf(Tile(1, 2)), emptyList(), emptyList(), emptyList())
        )
        val result = game.play(-1, Tile(1, 2), BoardEnd.RIGHT)
        assertEquals(game.hands, result.hands)
        assertEquals(game.chain, result.chain)
        assertEquals(0, result.currentSeat)
    }

    private fun TeamRound.canPlayAtForTest(tile: Tile, end: BoardEnd): Boolean =
        if (end == BoardEnd.LEFT) tile.matches(leftEnd!!) else tile.matches(rightEnd!!)
}
