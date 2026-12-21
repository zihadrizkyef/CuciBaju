package com.zihadrizkyef.cucibaju

import android.Manifest
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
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
import androidx.compose.foundation.lazy.itemsIndexed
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
import com.zihadrizkyef.cucibaju.Store.endAt
import com.zihadrizkyef.cucibaju.Store.index
import com.zihadrizkyef.cucibaju.Store.ringing
import com.zihadrizkyef.cucibaju.Store.runPlan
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
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Ocean, background = Foam)) { App(this) }
        }
    }
}

private fun emojiFor(title: String): String {
    val t = title.lowercase()
    return when {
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
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            index = c.index; ringing = c.ringing; endAt = c.endAt
            now = System.currentTimeMillis()
            delay(500)
        }
    }

    val askNotif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) { askNotif.launch(Manifest.permission.POST_NOTIFICATIONS) }

    Box(Modifier.fillMaxSize().background(Foam)) {
        if (index < 0) Setup(c) else Running(c, index, ringing, endAt, now)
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
    fun save() = Store.savePlan(c, plan.toList())

    Column(Modifier.fillMaxSize()) {
        Header("Cuci Baju 🫧", "${plan.size} langkah · total ${plan.sumOf { it.minutes }} menit")
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 110.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(plan) { i, s ->
                Row(
                    Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(20.dp))
                        .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(44.dp).clip(CircleShape).background(Foam), contentAlignment = Alignment.Center) {
                        Text(emojiFor(s.title), fontSize = 22.sp)
                    }
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp).clickable { editing = i }) {
                        Text("Langkah ${i + 1}", fontSize = 11.sp, color = Ocean, fontWeight = FontWeight.Bold)
                        Text(s.title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Deep)
                    }
                    Row(
                        Modifier.background(Foam, RoundedCornerShape(50)).padding(horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Pill("−") { plan[i] = s.copy(minutes = (s.minutes - 1).coerceAtLeast(1)); save() }
                        Text("${s.minutes} mnt", Modifier.width(52.dp), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Deep)
                        Pill("+") { plan[i] = s.copy(minutes = (s.minutes + 1).coerceAtMost(999)); save() }
                    }
                    Pill("✕", Alarm) { plan.removeAt(i); save() }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    TextButton({ plan.add(Step("Langkah baru", 5)); save(); editing = plan.lastIndex }) { Text("＋ Tambah langkah", color = Ocean) }
                    TextButton({ plan.clear(); plan.addAll(Store.defaultPlan); save() }) { Text("Reset", color = Color.Gray) }
                }
            }
        }
    }

    Button(
        { if (plan.isNotEmpty()) { save(); Engine.start(c) } },
        Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(20.dp).fillMaxWidth().height(60.dp),
        shape = RoundedCornerShape(30.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Ocean)
    ) { Text("Mulai cuci", fontSize = 18.sp, fontWeight = FontWeight.Bold) }

    if (editing in plan.indices) {
        var text by remember(editing) { mutableStateOf(plan[editing].title) }
        AlertDialog(
            onDismissRequest = { editing = -1 },
            title = { Text("Nama langkah") },
            text = { OutlinedTextField(text, { text = it }, singleLine = true) },
            confirmButton = {
                TextButton({ plan[editing] = plan[editing].copy(title = text.ifBlank { "Langkah" }); save(); editing = -1 }) { Text("Simpan") }
            },
            dismissButton = { TextButton({ editing = -1 }) { Text("Batal") } }
        )
    }
}

@Composable
private fun Pill(label: String, color: Color = Ocean, onClick: () -> Unit) {
    Box(Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(label, fontSize = 18.sp, color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Running(c: Context, index: Int, ringing: Boolean, endAt: Long, now: Long) {
    val plan = c.runPlan
    val step = plan.getOrNull(index) ?: return
    val total = step.minutes * 60_000L
    val left = (endAt - now).coerceAtLeast(0)
    val nextStep = plan.getOrNull(index + 1)
    val accent = if (ringing) Alarm else Aqua

    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        1f, if (ringing) 0.35f else 1f, infiniteRepeatable(tween(500), RepeatMode.Reverse), label = "a"
    )

    Column(Modifier.fillMaxSize()) {
        Header(
            "Langkah ${index + 1} dari ${plan.size}",
            if (ringing) "Waktu habis, ayo lanjut!" else "Boleh di-minimize, alarm tetap bunyi",
            if (ringing) Color(0xFF7A1F1A) else Deep
        )

        Box(Modifier.fillMaxWidth().padding(top = 28.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.fillMaxWidth(0.68f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val w = 18.dp.toPx()
                    val inset = Offset(w / 2, w / 2)
                    val sz = Size(size.width - w, size.height - w)
                    drawArc(Color(0xFFDCEEF4), 0f, 360f, false, inset, sz, style = Stroke(w))
                    val frac = if (ringing) 1f else 1f - left.toFloat() / total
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

        // Timeline: langkah sekarang tebal, sisanya redup; yang sudah lewat disembunyikan.
        LazyColumn(Modifier.weight(1f).padding(horizontal = 24.dp)) {
            itemsIndexed(plan) { i, s ->
                if (i < index) return@itemsIndexed
                Row(Modifier.padding(vertical = 5.dp).alpha(if (i == index) 1f else 0.55f), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(if (i == index) accent else Color(0xFFB7D3DC)))
                    Spacer(Modifier.width(12.dp))
                    Text(s.title, Modifier.weight(1f), fontWeight = if (i == index) FontWeight.Bold else FontWeight.Normal, color = Deep, fontSize = 14.sp)
                    Text("${s.minutes} mnt", fontSize = 12.sp, color = Color.Gray)
                }
            }
        }

        Column(Modifier.navigationBarsPadding().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (ringing) {
                Button(
                    { Engine.next(c) }, Modifier.fillMaxWidth().height(68.dp), shape = RoundedCornerShape(34.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Go)
                ) { Text(if (nextStep != null) "Mulai: ${nextStep.title}" else "Selesai semua ✓", fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
            } else {
                Button(
                    { Engine.next(c) }, Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Ocean)
                ) { Text(if (nextStep != null) "Lewati ke langkah berikutnya" else "Selesaikan sekarang", fontWeight = FontWeight.SemiBold) }
            }
            TextButton({ Engine.stop(c) }) { Text("Berhenti", color = Color.Gray) }
        }
    }
}
