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
import androidx.compose.ui.viewinterop.AndroidView
import dz.domino.engine.*

private val Navy = Color(0xFF071522)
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
    var target by remember { mutableIntStateOf(100) }
    var round by remember { mutableStateOf(TeamRound.newRound(mode, target)) }
    var selectedEnd by remember { mutableStateOf(BoardEnd.RIGHT) }
    var tableTheme by remember { mutableIntStateOf(0) }
    var cameraAngle by remember { mutableIntStateOf(0) }

    fun newRound() {
        round = TeamRound.newRound(mode, target, round.teamZeroScore, round.teamOneScore)
        selectedEnd = BoardEnd.RIGHT
    }
    fun afterHumanMove(updated: TeamRound) {
        var next = updated
        repeat(4) {
            if (!next.roundOver && next.currentSeat != 0) next = next.playComputerTurn()
        }
        round = next
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Gold, background = Navy)) {
        Column(Modifier.fillMaxSize().background(Navy).padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text("DOMINO RIVALS DZ", color = Gold, fontSize = 22.sp, fontWeight = FontWeight.Black)
            Text("دومينو جزائرية • أربعة لاعبين • فريقان متقابلان", color = Color.LightGray, fontSize = 11.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                ModePicker(mode) { mode = it; round = TeamRound.newRound(mode, target) }
                var targetOpen by remember { mutableStateOf(false) }
                Box {
                    TextButton(onClick = { targetOpen = true }) { Text("الهدف: $target", color = Gold) }
                    DropdownMenu(expanded = targetOpen, onDismissRequest = { targetOpen = false }) {
                        listOf(100, 150, 200).forEach { value ->
                            DropdownMenuItem(text = { Text("$value نقطة") }, onClick = {
                                targetOpen = false; target = value
                                round = TeamRound.newRound(mode, target, round.teamZeroScore, round.teamOneScore)
                            })
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                SeatLabel("اللاعب 2 • خصم", round.hands[1].size, round.currentSeat == 1)
                SeatLabel("اللاعب 3 • شريكك", round.hands[2].size, round.currentSeat == 2)
                SeatLabel("اللاعب 4 • خصم", round.hands[3].size, round.currentSeat == 3)
            }
            Spacer(Modifier.height(5.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Text("فريقك: ${round.teamZeroScore}", color = Gold, fontWeight = FontWeight.Bold)
                Text("الفريق المنافس: ${round.teamOneScore}", color = Color.White, fontWeight = FontWeight.Bold)
            }
            Box(Modifier.weight(1f).fillMaxWidth().border(2.dp, Gold, RoundedCornerShape(18.dp))
                .background(Color(0xFF102C25), RoundedCornerShape(18.dp)).padding(3.dp)) {
                AndroidView(factory = { context -> Domino3DView(context) },
                    update = {
                        it.setTiles(round.chain)
                        it.setTableTheme(tableTheme)
                        it.setCamera(cameraAngle.toFloat())
                    }, modifier = Modifier.fillMaxSize())
                Column(Modifier.align(Alignment.BottomCenter).padding(8.dp)
                    .background(Color(0xDD071522), RoundedCornerShape(10.dp)).padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("الطرف الأيسر: ${round.leftEnd ?: "—"}  |  الطرف الأيمن: ${round.rightEnd ?: "—"}",
                        color = Gold, fontSize = 12.sp)
                    Text(round.message, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    if (round.roundOver) Text(if (round.matchOver) "انتهت المباراة" else "انتهت الجولة",
                        color = Gold, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(5.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Text("اختر جهة الوضع:", color = Color.White, fontSize = 12.sp)
                FilterChip(selected = selectedEnd == BoardEnd.LEFT, onClick = { selectedEnd = BoardEnd.LEFT },
                    label = { Text("يسار") })
                FilterChip(selected = selectedEnd == BoardEnd.RIGHT, onClick = { selectedEnd = BoardEnd.RIGHT },
                    label = { Text("يمين") })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                SeatLabel("أنت • اللاعب 1", round.hands[0].size, round.currentSeat == 0)
                Text("شريكك: اللاعب 3", color = Color.LightGray, fontSize = 11.sp)
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                round.hands[0].forEach { tile ->
                    TileView(tile, round.currentSeat == 0 && !round.roundOver) {
                        afterHumanMove(round.play(0, tile, selectedEnd))
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { round = round.pass(0); if (!round.roundOver) afterHumanMove(round) },
                    enabled = round.currentSeat == 0 && !round.roundOver && round.legalTiles(0).isEmpty()) {
                    Text("فايت / تمرير", color = Color.White)
                }
                Button(onClick = { newRound() }, enabled = round.roundOver) { Text("جولة جديدة") }
            }
            Text("اسحب إصبعك على الطاولة لتغيير زاوية الكاميرا • أحجار الخصوم مخفية",
                color = Color.LightGray, fontSize = 9.sp)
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
                val experimental = item == GameMode.CROSS || item == GameMode.KOZEL
                DropdownMenuItem(
                    enabled = !experimental,
                    text = { Text(item.title + if (experimental) " — قيد التطوير" else "") },
                    onClick = { expanded = false; onMode(item) }
                )
            }
        }
    }
}

@Composable
private fun ThemePicker(theme: Int, onTheme: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }) {
            Text(listOf("أخضر", "أزرق", "خمري")[theme], color = Gold, fontSize = 11.sp)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            listOf("أخضر", "أزرق", "خمري").forEachIndexed { index, label ->
                DropdownMenuItem(text = { Text(label) }, onClick = {
                    expanded = false
                    onTheme(index)
                })
            }
        }
    }
}

@Composable
private fun SeatLabel(label: String, count: Int, active: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = if (active) Gold else Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp)
        Text("$count حجر", color = Color.LightGray, fontSize = 10.sp)
    }
}

@Composable
private fun TileView(tile: Tile, enabled: Boolean, onClick: () -> Unit) {
    Row(Modifier.padding(2.dp).width(62.dp).height(42.dp).background(Ivory, RoundedCornerShape(6.dp))
        .border(if (enabled) 1.dp else 0.5.dp, Color(0xFFB6A98C), RoundedCornerShape(6.dp))
        .clickable(enabled = enabled, onClick = onClick).padding(3.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
        PipFace(tile.left)
        Box(Modifier.width(1.dp).fillMaxHeight().background(Color.DarkGray))
        PipFace(tile.right)
    }
}

@Composable
private fun PipFace(n: Int) {
    Text(n.toString(), color = Color(0xFF18212A), fontWeight = FontWeight.Bold, fontSize = 17.sp)
}
