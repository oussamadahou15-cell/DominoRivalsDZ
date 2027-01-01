package dz.domino.rivals

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dz.domino.engine.*

private val Navy = Color(0xFF071522)
private val Felt = Color(0xFF14513E)
private val Gold = Color(0xFFE6C477)
private val Ivory = Color(0xFFF5F0E4)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { DominoApp() }
    }
}

@Composable
private fun DominoApp() {
    var mode by remember { mutableStateOf(GameMode.DRAW) }
    var game by remember { mutableStateOf(Game.newGame(mode)) }
    MaterialTheme(colorScheme = darkColorScheme(primary = Gold, background = Navy)) {
        Column(Modifier.fillMaxSize().background(Navy).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("DOMINO RIVALS DZ", color = Gold, fontSize = 23.sp, fontWeight = FontWeight.Black)
            Text("نسخة مستقلة • لاعب ضد الكمبيوتر", color = Color.LightGray, fontSize = 11.sp)
            Spacer(Modifier.height(8.dp))
            ModePicker(mode) { mode = it; game = Game.newGame(it) }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                ScoreLabel("الكمبيوتر", game.computerScore, game.opponent.size)
                ScoreLabel("أنت", game.humanScore, game.hand.size)
            }
            Spacer(Modifier.height(8.dp))
            Box(Modifier.weight(1f).fillMaxWidth().background(Felt, RoundedCornerShape(20.dp))
                .border(2.dp, Gold, RoundedCornerShape(20.dp)).padding(8.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("طاولة اللعب", color = Color.White.copy(alpha=.7f), fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        if (game.chain.isEmpty()) Text("ابدأ بوضع أي حجر", color = Color.White)
                        game.chain.forEach { TileView(it, false) {} }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("طرفا اللعب: ${game.leftEnd ?: "—"}  |  ${game.rightEnd ?: "—"}", color = Gold, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(game.message, color = Color.White, fontWeight = FontWeight.SemiBold)
                    if (game.isOver) Text("انتهت الجولة", color = Gold, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { game = game.drawHuman() }, enabled = mode == GameMode.DRAW && game.currentPlayer == 0 && game.boneyard.isNotEmpty() && !game.isOver) { Text("سحب") }
                OutlinedButton(onClick = { game = game.passHuman(); if (!game.isOver && game.currentPlayer == 1) game = game.computerTurn() }, enabled = game.currentPlayer == 0 && !game.isOver) { Text("تمرير", color = Color.White) }
                OutlinedButton(onClick = { game = Game.newGame(mode, game.humanScore, game.computerScore) }) { Text("جولة جديدة", color = Color.White) }
            }
            Text("أحجارك (${game.hand.size}) — اضغط على حجر للعبه", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical=8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                game.hand.forEach { tile ->
                    TileView(tile, true) {
                        val updated = game.playHuman(tile)
                        game = if (!updated.isOver && updated.currentPlayer == 1) updated.computerTurn() else updated
                    }
                }
            }
            Text("ملاحظة: Cross وKozel هنا قواعد مبسطة؛ لا تمثل كل اختلافات القواعد الإقليمية.", color = Color.LightGray, fontSize = 9.sp)
        }
    }
}

@Composable
private fun ModePicker(mode: GameMode, onMode: (GameMode) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }) { Text("النمط: ${mode.title}", color = Gold) }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            GameMode.values().forEach { item ->
                DropdownMenuItem(text = { Text(item.title) }, onClick = { expanded = false; onMode(item) })
            }
        }
    }
}

@Composable
private fun ScoreLabel(label: String, score: Int, tiles: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = Color.White, fontWeight = FontWeight.Bold)
        Text("النقاط: $score  •  الأحجار: $tiles", color = Gold, fontSize = 11.sp)
    }
}

@Composable
private fun TileView(tile: Tile, enabled: Boolean, onClick: () -> Unit) {
    Row(Modifier.padding(2.dp).width(64.dp).height(40.dp).background(Ivory, RoundedCornerShape(6.dp))
        .border(1.dp, Color(0xFFB6A98C), RoundedCornerShape(6.dp))
        .clickable(enabled=enabled, onClick=onClick).padding(3.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
        PipFace(tile.left)
        Box(Modifier.width(1.dp).fillMaxHeight().background(Color.DarkGray))
        PipFace(tile.right)
    }
}

@Composable
private fun PipFace(n: Int) {
    Text(n.toString(), color=Color(0xFF18212A), fontWeight=FontWeight.Bold, fontSize=17.sp)
}
