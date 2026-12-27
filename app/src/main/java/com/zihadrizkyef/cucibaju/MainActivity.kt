package com.zihadrizkyef.cucibaju

import android.Manifest
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.media.RingtoneManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zihadrizkyef.cucibaju.Store.drain
import com.zihadrizkyef.cucibaju.Store.endAt
import com.zihadrizkyef.cucibaju.Store.fill
import com.zihadrizkyef.cucibaju.Store.index
import com.zihadrizkyef.cucibaju.Store.ringing
import com.zihadrizkyef.cucibaju.Store.runPlan
import com.zihadrizkyef.cucibaju.Store.silenced
import com.zihadrizkyef.cucibaju.Store.sound
import kotlinx.coroutines.delay

private val Deep = Color(0xFF062F3F)
private val Ocean = Color(0xFF0E7C9B)
private val Aqua = Color(0xFF3DD6E8)
private val Foam = Color(0xFFF1F9FC)
private val Alarm = Color(0xFFFF5A4F)
private val Go = Color(0xFF1FB36B)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Header gelap digambar sampai belakang status bar, jadi ikonnya selalu putih.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Ocean, background = Foam)) { App(this) }
        }
    }
}

private fun emojiFor(title: String): String {
    val t = title.lowercase()
    return when {
        t == "cuci" -> "🌀"
        t == "bilas" -> "🫧"
        t == "pewangi" -> "🌸"
        "buang" in t -> "🚰"
        "putar" in t || "tuas" in t -> "🌀"
        "kering" in t -> "☀️"
        "isi" in t || "air" in t -> "💧"
        else -> "🧺"
    }
}

@Composable
private fun App(c: Context) {
    // Status proses dibaca ulang tiap setengah detik; alarm/tombol notifikasi mengubahnya dari luar activity.
    var index by remember { mutableIntStateOf(c.index) }
    var ringing by remember { mutableStateOf(c.ringing) }
    var endAt by remember { mutableLongStateOf(c.endAt) }
    var silenced by remember { mutableStateOf(c.silenced) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            index = c.index; ringing = c.ringing; endAt = c.endAt; silenced = c.silenced
            now = System.currentTimeMillis()
            delay(500)
        }
    }

    val askNotif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) { askNotif.launch(Manifest.permission.POST_NOTIFICATIONS) }

    Box(Modifier.fillMaxSize().background(Foam)) {
        if (index < 0) Setup(c) else Running(c, index, ringing, silenced, endAt, now)
    }
}

@Composable
private fun Header(title: String, sub: String, color: Color = Deep) {
    Column(
        Modifier.fillMaxWidth()
            .background(Brush.verticalGradient(listOf(color, Ocean)), RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .statusBarsPadding().padding(horizontal = 24.dp, vertical = 22.dp)
    ) {
        Text(title, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
        Text(sub, color = Color.White.copy(alpha = 0.75f), fontSize = 14.sp)
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.Setup(c: Context) {
    val plan = remember { mutableStateListOf<Step>().apply { addAll(Store.plan(c)) } }
    var editing by remember { mutableIntStateOf(-1) }
    var open by remember { mutableStateOf<String?>(null) }
    fun save() = Store.savePlan(c, plan.toList())
    var fill by remember { mutableIntStateOf(c.fill) }
    var drain by remember { mutableIntStateOf(c.drain) }
    fun setWater(newFill: Int, newDrain: Int) {
        fill = newFill.coerceIn(1, 999); drain = newDrain.coerceIn(1, 999)
        c.fill = fill; c.drain = drain
        plan.indices.forEach { plan[it] = Store.withWater(c, plan[it]) }
        save()
    }

    var soundName by remember { mutableStateOf(soundName(c)) }
    val pickSound = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        @Suppress("DEPRECATION")
        val uri = result.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
        if (uri != null) { // null = batal
            c.sound = uri.takeIf { it != Settings.System.DEFAULT_ALARM_ALERT_URI }?.toString()
            soundName = soundName(c)
        }
    }

    Column(Modifier.fillMaxSize()) {
        Header("Cuci Baju 🫧", "${plan.sumOf { it.minutes }} mnt")
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Isi dan buang air cukup diatur sekali, berlaku di semua tahap.
            item {
                Column(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(24.dp)).padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)) {
                    WaterRow(Store.FILL, fill) { setWater(it, drain) }
                    WaterRow(Store.DRAIN, drain) { setWater(fill, it) }
                }
            }
            // Satu kartu per tahap; detail langkahnya baru muncul kalau kartu diketuk.
            items(plan.map { it.group }.distinct()) { group ->
                val steps = plan.indices.filter { plan[it].group == group }
                Column(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(24.dp))) {
                    Row(
                        Modifier.fillMaxWidth().clickable { open = if (open == group) null else group }.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(emojiFor(group), fontSize = 30.sp)
                        Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                            Text(group, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Deep)
                            Text("${steps.sumOf { plan[it].minutes }} mnt ${if (open == group) "▴" else "▾"}", fontSize = 13.sp, color = Color.Gray)
                        }
                        PlayButton(48) { save(); Engine.start(c, steps.first()) }
                    }
                    if (open == group) {
                        steps.forEach { i ->
                            val s = plan[i]
                            Row(Modifier.padding(start = 16.dp, end = 6.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                PlayButton(30) { save(); Engine.start(c, i) }
                                Text(s.title, Modifier.weight(1f).clickable { editing = i }.padding(horizontal = 12.dp), fontSize = 15.sp, color = Deep)
                                if (Store.isWater(s)) Text("${s.minutes} mnt", Modifier.width(104.dp), textAlign = TextAlign.Center, fontSize = 14.sp, color = Color.Gray)
                                else {
                                    Pill("−") { plan[i] = s.copy(minutes = (s.minutes - 1).coerceAtLeast(1)); save() }
                                    Text("${s.minutes}", Modifier.width(32.dp), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, color = Deep)
                                    Pill("+") { plan[i] = s.copy(minutes = (s.minutes + 1).coerceAtMost(999)); save() }
                                }
                                Pill("✕", Alarm) { plan.removeAt(i); save() }
                            }
                        }
                        TextButton({ val at = steps.last() + 1; plan.add(at, Step("Langkah baru", 5, group)); save(); editing = at }) {
                            Text("＋ Tambah", color = Ocean)
                        }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    TextButton({
                        pickSound.launch(
                            Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                                .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                                .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                .putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI, Settings.System.DEFAULT_ALARM_ALERT_URI)
                                .putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Engine.soundUri(c))
                        )
                    }, Modifier.weight(1f, fill = false)) { Text("🔔 $soundName", color = Ocean, maxLines = 1) }
                    TextButton({ plan.clear(); plan.addAll(Store.defaultPlan); setWater(Store.DEFAULT_FILL, Store.DEFAULT_DRAIN) }) { Text("Reset", color = Color.Gray) }
                }
            }
        }
    }

    Button(
        { if (plan.isNotEmpty()) { save(); Engine.start(c) } },
        Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(20.dp).fillMaxWidth().height(60.dp),
        shape = RoundedCornerShape(30.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Ocean)
    ) { Text("Mulai dari awal", fontSize = 18.sp, fontWeight = FontWeight.Bold) }

    if (editing in plan.indices) {
        var text by remember(editing) { mutableStateOf(plan[editing].title) }
        AlertDialog(
            onDismissRequest = { editing = -1 },
            title = { Text("Nama") },
            text = { OutlinedTextField(text, { text = it }, singleLine = true) },
            confirmButton = {
                TextButton({ plan[editing] = Store.withWater(c, plan[editing].copy(title = text.ifBlank { "Langkah" })); save(); editing = -1 }) { Text("Simpan") }
            },
            dismissButton = { TextButton({ editing = -1 }) { Text("Batal") } }
        )
    }
}

private fun soundName(c: Context): String =
    RingtoneManager.getRingtone(c, Engine.soundUri(c))?.getTitle(c) ?: "Nada"

@Composable
private fun WaterRow(title: String, minutes: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(emojiFor(title), fontSize = 18.sp)
        Text(title, Modifier.weight(1f).padding(horizontal = 12.dp), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Deep)
        Pill("−") { onChange(minutes - 1) }
        Text("$minutes", Modifier.width(32.dp), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, color = Deep)
        Pill("+") { onChange(minutes + 1) }
        Spacer(Modifier.width(36.dp)) // sejajar dengan kolom ✕ di kartu tahap
    }
}

@Composable
private fun PlayButton(size: Int, onClick: () -> Unit) {
    Box(
        Modifier.size(size.dp).clip(CircleShape).background(Ocean).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Text("▶", fontSize = (size / 3).sp, color = Color.White) }
}

@Composable
private fun Pill(label: String, color: Color = Ocean, onClick: () -> Unit) {
    Box(Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(label, fontSize = 18.sp, color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Running(c: Context, index: Int, ringing: Boolean, silenced: Boolean, endAt: Long, now: Long) {
    val plan = c.runPlan
    val step = plan.getOrNull(index) ?: return
    val total = step.minutes * 60_000L
    val left = (endAt - now).coerceAtLeast(0)
    val nextStep = plan.getOrNull(index + 1)
    val accent = if (ringing) Alarm else Aqua

    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        1f, if (ringing && !silenced) 0.35f else 1f, infiniteRepeatable(tween(500), RepeatMode.Reverse), label = "a"
    )

    val groups = plan.map { it.group }.distinct()
    val inGroup = plan.indices.filter { plan[it].group == step.group }

    Column(Modifier.fillMaxSize()) {
        Header(
            step.group,
            if (ringing) "Waktu habis" else "${inGroup.indexOf(index) + 1} dari ${inGroup.size}",
            if (ringing) Color(0xFF7A1F1A) else Deep
        )

        Box(Modifier.fillMaxWidth().padding(top = 20.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.fillMaxWidth(0.62f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val w = 18.dp.toPx()
                    val inset = Offset(w / 2, w / 2)
                    val sz = Size(size.width - w, size.height - w)
                    drawArc(Color(0xFFDCEEF4), 0f, 360f, false, inset, sz, style = Stroke(w))
                    val frac = if (ringing) 1f else (1f - left.toFloat() / total).coerceIn(0f, 1f)
                    drawArc(accent.copy(alpha = pulse), -90f, 360f * frac, false, inset, sz, style = Stroke(w, cap = StrokeCap.Round))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(emojiFor(step.title), fontSize = 34.sp)
                    Text(
                        if (ringing) "00:00" else "%02d:%02d".format(left / 60_000, left / 1000 % 60),
                        fontSize = 46.sp, fontWeight = FontWeight.ExtraBold, color = if (ringing) Alarm else Deep
                    )
                }
            }
        }
        Text(
            step.title, Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 14.dp),
            textAlign = TextAlign.Center, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Deep
        )

        if (nextStep != null) Text(
            "Lalu: ${nextStep.title}", Modifier.fillMaxWidth(), textAlign = TextAlign.Center, color = Color.Gray
        )
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)) {
            if (!ringing) AdjustButton("−1 mnt") { Engine.adjust(c, -1) }
            AdjustButton("+1 mnt") { Engine.adjust(c, 1) }
        }
        Spacer(Modifier.weight(1f))

        // Progres per tahap, bukan daftar semua langkah.
        Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val current = groups.indexOf(step.group)
            groups.forEachIndexed { g, name ->
                Column(Modifier.weight(1f).alpha(if (g == current) 1f else 0.5f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(if (g <= current) Ocean else Color(0xFFB7D3DC)))
                    Text(name, fontSize = 12.sp, color = Deep, fontWeight = if (g == current) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }

        Column(Modifier.navigationBarsPadding().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (ringing) {
                if (!silenced) Button(
                    { Engine.silence(c) }, Modifier.fillMaxWidth().padding(bottom = 10.dp).height(68.dp), shape = RoundedCornerShape(34.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Alarm)
                ) { Text("Matikan alarm", fontSize = 17.sp, fontWeight = FontWeight.Bold) }
                Button(
                    { Engine.next(c) }, Modifier.fillMaxWidth().height(68.dp), shape = RoundedCornerShape(34.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Go)
                ) { Text(if (nextStep != null) "Lanjut: ${nextStep.title}" else "Selesai ✓", fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
            } else {
                Button(
                    { Engine.next(c) }, Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Ocean)
                ) { Text(if (nextStep != null) "Lewati" else "Selesai", fontWeight = FontWeight.SemiBold) }
            }
            TextButton({ Engine.stop(c) }) { Text("Berhenti", color = Color.Gray) }
        }
    }
}

@Composable
private fun AdjustButton(label: String, onClick: () -> Unit) {
    Button(
        onClick, Modifier.width(112.dp).height(52.dp), shape = RoundedCornerShape(26.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Ocean)
    ) { Text(label, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
}
