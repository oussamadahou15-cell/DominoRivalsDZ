package dz.domino.rivals

import android.os.Bundle
import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.platform.LocalContext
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
    var customTargetOpen by remember { mutableStateOf(false) }
    var customTargetText by remember { mutableStateOf("100") }
    var round by remember { mutableStateOf(TeamRound.newRound(mode, target)) }
    val context = LocalContext.current
    val btStatus = remember { mutableStateOf("Bluetooth غير متصل") }
    val btLastMessage = remember { mutableStateOf("") }
    val btSession = remember {
        BluetoothClassicSession(BluetoothAdapter.getDefaultAdapter(),
            onStatus = { btStatus.value = it },
            onMessage = { btLastMessage.value = it })
    }
    var btPendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var btDevices by remember { mutableStateOf(emptyList<android.bluetooth.BluetoothDevice>()) }
    var btMenuOpen by remember { mutableStateOf(false) }
    val btPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) btPendingAction?.invoke()
        else btStatus.value = "يجب السماح بصلاحية Bluetooth للاتصال"
        btPendingAction = null
    }
    fun withBluetoothPermission(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            btPendingAction = action
            btPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
        } else action()
    }
    DisposableEffect(btSession) { onDispose { btSession.close() } }
    var tableTheme by remember { mutableIntStateOf(0) }
    var cameraAngle by remember { mutableIntStateOf(0) }
    var cameraPresetVersion by remember { mutableIntStateOf(0) }
    val sounds = remember { TableSoundEffects() }
    DisposableEffect(Unit) { onDispose { sounds.release() } }

    fun newRound() {
        round = if (round.matchOver) TeamRound.newRound(mode, target)
        else TeamRound.newRound(mode, target, round.teamZeroScore, round.teamOneScore)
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
                Column(Modifier.weight(1f)) {
                    Text(btStatus.value, color = if (btStatus.value.startsWith("متصل")) Gold else Color.LightGray,
                        fontSize = 10.sp, maxLines = 2)
                    if (btLastMessage.value.isNotBlank())
                        Text("رسالة الجهاز: ${btLastMessage.value}", color = Color.LightGray, fontSize = 9.sp, maxLines = 1)
                }
                TextButton(onClick = {
                    withBluetoothPermission { btSession.host() }
                }) { Text("استضافة", color = Gold, fontSize = 11.sp) }
                Box {
                    TextButton(onClick = {
                        withBluetoothPermission {
                            btDevices = btSession.pairedDevices()
                            btMenuOpen = true
                        }
                    }) { Text("اتصال بجهاز مقترن", color = Gold, fontSize = 11.sp) }
                    DropdownMenu(expanded = btMenuOpen, onDismissRequest = { btMenuOpen = false }) {
                        if (btDevices.isEmpty()) {
                            DropdownMenuItem(text = { Text("لا توجد أجهزة مقترنة؛ اقترن من إعدادات الهاتف أولاً") },
                                onClick = { btMenuOpen = false })
                        } else btDevices.forEach { device ->
                            DropdownMenuItem(
                                text = { Text("${device.name ?: "جهاز Bluetooth"} • ${device.address}") },
                                onClick = {
                                    btMenuOpen = false
                                    withBluetoothPermission { btSession.connect(device) }
                                }
                            )
                        }
                    }
                }
            }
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
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                ThemePicker(tableTheme) { tableTheme = it }
                Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                    listOf(0, 30, 60, 90).forEach { angle ->
                        TextButton(onClick = { cameraAngle = angle; cameraPresetVersion++ }) {
                            Text("${angle}°", color = if (cameraAngle == angle) Gold else Color.LightGray,
                                fontSize = 10.sp)
                        }
                    }
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth().border(2.dp, Gold, RoundedCornerShape(18.dp))
                .background(Color(0xFF102C25), RoundedCornerShape(18.dp)).padding(3.dp)) {
                FilamentDominoScene(
                    chain = round.chain,
                    hand = round.hands[0],
                    tableTheme = tableTheme,
                    cameraAngle = cameraAngle,
                    modifier = Modifier.fillMaxSize()
                )
                // Invisible native touch layer keeps the existing tested drag/pick logic.
                // All visible geometry is rendered by Filament above it.
                AndroidView(factory = { context -> Domino3DView(context) },
                    update = {
                        it.alpha = 0f
                        it.setTiles(round.chain)
                        it.setHandTiles(round.hands[0])
                        it.setTableTheme(tableTheme)
                        it.setCameraPreset(cameraAngle.toFloat(), cameraPresetVersion)
                        it.onDragStarted = { sounds.drag() }
                        it.onTileDropped = { tile, end ->
                            if (round.currentSeat == 0 && !round.roundOver) {
                                val updated = round.play(0, tile, end)
                                if (updated.chain != round.chain) sounds.qarqaba()
                                afterHumanMove(updated)
                            }
                        }
                    }, modifier = Modifier.fillMaxSize())
                Column(Modifier.align(Alignment.TopCenter).padding(8.dp)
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
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                SeatLabel("أنت • اللاعب 1", round.hands[0].size, round.currentSeat == 0)
                Text("اسحب الحجر إلى يسار أو يمين السلسلة", color = Gold, fontSize = 10.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    val passed = round.pass(0)
                    if (passed.roundOver) sounds.balaa() else sounds.fait()
                    round = passed
                    if (!round.roundOver) afterHumanMove(round)
                },
                    enabled = round.currentSeat == 0 && !round.roundOver && round.legalTiles(0).isEmpty()) {
                    Text("فايت / تمرير", color = Color.White)
                }
                Button(onClick = { newRound() }, enabled = round.roundOver) {
                    Text(if (round.matchOver) "مباراة جديدة" else "جولة جديدة")
                }
            }
            Text("اسحب إصبعك على الطاولة لتغيير زاوية الكاميرا • أحجار الخصوم مخفية",
                color = Color.LightGray, fontSize = 9.sp)
        }
        if (customTargetOpen) {
        AlertDialog(
            onDismissRequest = { customTargetOpen = false },
            title = { Text("تحديد هدف المباراة") },
            text = {
                OutlinedTextField(
                    value = customTargetText,
                    onValueChange = { value -> customTargetText = value.filter(Char::isDigit).take(5) },
                    label = { Text("عدد النقاط") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val chosen = customTargetText.toIntOrNull()
                    if (chosen != null && chosen > 0) {
                        target = chosen
                        round = TeamRound.newRound(mode, target, round.teamZeroScore, round.teamOneScore)
                        customTargetOpen = false
                    }
                }) { Text("اعتماد") }
            },
            dismissButton = {
                TextButton(onClick = { customTargetOpen = false }) { Text("إلغاء") }
            }
        )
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

