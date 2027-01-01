package dz.domino.engine

import org.junit.Assert.*
import org.junit.Test

class BluetoothMatchAuthorityTest {
    @Test fun remoteMoveIsValidatedByHostAndAiAdvancesToHost() {
        val round = TeamRound(
            mode = GameMode.BLOCK,
            hands = listOf(
                listOf(Tile(1, 3)), listOf(Tile(4, 5)),
                listOf(Tile(2, 4), Tile(0, 0)), listOf(Tile(0, 6), Tile(5, 5))
            ),
            chain = listOf(Tile(1, 2)),
            currentSeat = 2
        )
        val authority = BluetoothMatchAuthority(round)
        val response = authority.receive(RemoteCommand.Move(2, Tile(2, 4), BoardEnd.RIGHT).encode())
        val snapshot = RoundSnapshot.decode(response)
        assertEquals(0, authority.round.currentSeat)
        assertEquals(2, snapshot.receiverSeat)
        assertFalse(snapshot.privateHand.contains(Tile(1, 3)))
        assertEquals(1, snapshot.handCounts[0])
        assertEquals(1, snapshot.handCounts[2])
    }

    @Test fun remoteCannotPlayOutOfTurnOrControlAnotherSeat() {
        val round = TeamRound(
            mode = GameMode.BLOCK,
            hands = listOf(listOf(Tile(1, 2)), listOf(Tile(3, 4)),
                listOf(Tile(5, 6)), listOf(Tile(0, 0)))
        )
        val authority = BluetoothMatchAuthority(round)
        val wrongTurn = authority.receive(RemoteCommand.Move(2, Tile(5, 6), BoardEnd.RIGHT).encode())
        assertEquals("ERR1|NOT_YOUR_TURN", wrongTurn)
        val wrongSeat = authority.receive(RemoteCommand.Pass(1).encode())
        assertEquals("ERR1|WRONG_SEAT", wrongSeat)
        assertEquals(round, authority.round)
    }

    @Test fun remoteCannotPassWhenItHasALegalTile() {
        val round = TeamRound(
            mode = GameMode.BLOCK,
            hands = listOf(emptyList(), emptyList(),
                listOf(Tile(2, 5)), emptyList()),
            chain = listOf(Tile(1, 2)),
            currentSeat = 2
        )
        val authority = BluetoothMatchAuthority(round)
        assertEquals("ERR1|ILLEGAL_PASS", authority.receive(RemoteCommand.Pass(2).encode()))
        assertEquals(round, authority.round)
    }

    @Test fun hostMoveAdvancesComputerAndCreatesRemoteTurnSnapshot() {
        val round = TeamRound(
            mode = GameMode.BLOCK,
            hands = listOf(listOf(Tile(1, 2), Tile(0, 0)), listOf(Tile(2, 3), Tile(5, 5)),
                listOf(Tile(3, 4), Tile(0, 6)), listOf(Tile(4, 5), Tile(1, 1)))
        )
        val authority = BluetoothMatchAuthority(round)
        val response = authority.hostPlay(Tile(1, 2), BoardEnd.RIGHT)
        assertNotNull(response)
        assertEquals(2, authority.round.currentSeat)
        assertEquals(2, RoundSnapshot.decode(response!!).receiverSeat)
    }
}
