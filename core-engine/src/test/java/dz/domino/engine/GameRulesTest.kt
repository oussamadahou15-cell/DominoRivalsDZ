package dz.domino.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GameRulesTest {
    @Test fun doubleSixDeckHasTwentyEightUniqueTiles() {
        val game = Game.newGame(random = Random(7))
        assertEquals(7, game.hand.size)
        assertEquals(7, game.opponent.size)
        assertEquals(14, game.boneyard.size)
        assertEquals(28, (game.hand + game.opponent + game.boneyard).toSet().size)
    }

    @Test fun firstMoveCanUseAnyTile() {
        val game = Game.newGame(random = Random(11))
        assertTrue(game.hand.all { game.canPlay(it) })
    }
}
