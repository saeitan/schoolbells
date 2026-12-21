package com.example.bells

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.cos
import kotlin.math.sin

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
        )
        if (Build.VERSION.SDK_INT >= 29) {
            window.isNavigationBarContrastEnforced = false
        }
        setContent { BellApp() }
    }
}

// ---------- One UI style palette ----------

@Immutable
class Pal(
    val bg: Color,
    val card: Color,
    val text: Color,
    val muted: Color,
    val divider: Color,
    val dark: Boolean,
)

private val LightPal = Pal(
    bg = Color(0xFFF2F3F7), card = Color.White, text = Color(0xFF111318),
    muted = Color(0xFF7A7F8C), divider = Color(0x14000000), dark = false,
)
private val DarkPal = Pal(
    bg = Color.Black, card = Color(0xFF1B1C20), text = Color(0xFFF2F3F7),
    muted = Color(0xFF8E93A0), divider = Color(0x1FFFFFFF), dark = true,
)
val LocalPal = staticCompositionLocalOf { LightPal }

private val Indigo = Color(0xFF6C7CFF)
private val Violet = Color(0xFFB06CFF)
private val Teal = Color(0xFF27D3A8)
private val Sky = Color(0xFF4DB8FF)
private val Slate = Color(0xFF8D97B8)
private val Lilac = Color(0xFFC2B5E8)

@Composable
fun BellApp() {
    val dark = isSystemInDarkTheme()
    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
        CompositionLocalProvider(LocalPal provides (if (dark) DarkPal else LightPal)) {
            BellScreen()
        }
    }
}

// ---------- Helpers ----------

private val TIME_FMT = DateTimeFormatter.ofPattern("HH:mm")
private val DAY_NAMES = listOf(
    "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday",
)
private val DAY_SHORT = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
private val MONTHS = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December",
)
private val WEEK_ORDER = listOf(
    DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
    DayOfWeek.THURSDAY, DayOfWeek.FRIDAY,
)

private fun fmt(totalSec: Long): String {
    val s = totalSec.coerceAtLeast(0)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%02d:%02d".format(m, sec)
}

private fun secBetween(a: LocalTime, b: LocalTime) = ChronoUnit.SECONDS.between(a, b)

private fun nextInfo(today: DayOfWeek): String {
    val n = nextSchoolStart(today) ?: return ""
    val label = if (n.first == today.plus(1)) "tomorrow" else DAY_NAMES[n.first.value - 1]
    return "Next lesson: $label at ${n.second.format(TIME_FMT)}"
}

private class HeroState(
    val pill: String,
    val headline: String,
    val timer: String,
    val caption: String,
    val footer: String?,
    val progress: Float,
    val accent: Color,
    val accent2: Color,
)

// ---------- Screen ----------

@Composable
fun BellScreen() {
    val pal = LocalPal.current
    var now by remember { mutableStateOf(LocalTime.now()) }
    var today by remember { mutableStateOf(LocalDate.now()) }
    val owner = LocalLifecycleOwner.current

    // Tick once per second, only while the app is on screen
    LaunchedEffect(owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                now = LocalTime.now()
                today = LocalDate.now()
                delay(1000 - System.currentTimeMillis() % 1000)
            }
        }
    }

    val dow = today.dayOfWeek
    val phase = phaseAt(now, dow)
    var selected by remember {
        mutableStateOf(
            if (WEEK.containsKey(LocalDate.now().dayOfWeek)) LocalDate.now().dayOfWeek
            else DayOfWeek.MONDAY
        )
    }

    val hero = when (phase) {
        is Phase.InLesson -> {
            val l = phase.lesson
            val total = secBetween(l.start, l.end).coerceAtLeast(1)
            val left = secBetween(now, l.end)
            HeroState(
                pill = if (l.number == 0) "Zero period" else "Lesson ${l.number}",
                headline = l.name,
                timer = fmt(left),
                caption = "until lesson ends · ${l.end.format(TIME_FMT)}",
                footer = phase.next?.let { "Next · ${it.name}, ${it.start.format(TIME_FMT)}" }
                    ?: "Last lesson of the day",
                progress = 1f - left.toFloat() / total,
                accent = Indigo, accent2 = Violet,
            )
        }
        is Phase.Break -> {
            val total = secBetween(phase.prev.end, phase.next.start).coerceAtLeast(1)
            val left = secBetween(now, phase.next.start)
            HeroState(
                pill = "Break",
                headline = "Next: ${phase.next.name}",
                timer = fmt(left),
                caption = "until lesson ${phase.next.number} · ${phase.next.start.format(TIME_FMT)}",
                footer = null,
                progress = 1f - left.toFloat() / total,
                accent = Teal, accent2 = Sky,
            )
        }
        is Phase.Before -> HeroState(
            pill = "Starting soon",
            headline = phase.first.name,
            timer = fmt(secBetween(now, phase.first.start)),
            caption = "until start · ${phase.first.start.format(TIME_FMT)}",
            footer = null,
            progress = 0f,
            accent = Slate, accent2 = Lilac,
        )
        Phase.Finished -> HeroState(
            pill = "Done",
            headline = "School's out",
            timer = "—",
            caption = nextInfo(dow),
            footer = null,
            progress = 1f,
            accent = Slate, accent2 = Lilac,
        )
        Phase.DayOff -> HeroState(
            pill = "Day off",
            headline = "No lessons today",
            timer = "—",
            caption = nextInfo(dow),
            footer = null,
            progress = 0f,
            accent = Slate, accent2 = Lilac,
        )
    }

    val currentNumber = (phase as? Phase.InLesson)?.lesson?.number

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(pal.bg)
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(24.dp))
        Text(
            DAY_NAMES[dow.value - 1],
            style = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.Bold, color = pal.text),
        )
        Text(
            "${MONTHS[today.monthValue - 1]} ${today.dayOfMonth}",
            style = TextStyle(fontSize = 16.sp, color = pal.muted),
        )
        Spacer(Modifier.height(20.dp))

        Hero(hero)

        Spacer(Modifier.height(20.dp))
        DayChips(selected = selected, onSelect = { selected = it })
        Spacer(Modifier.height(12.dp))

        LessonList(
            lessons = WEEK[selected].orEmpty(),
            now = now,
            isToday = selected == dow,
            currentNumber = currentNumber,
            accent = Indigo,
        )
        Spacer(Modifier.height(32.dp))
    }
}

// ---------- Hero card with fluid background ----------

@Composable
private fun Hero(s: HeroState) {
    val pal = LocalPal.current
    val c1 by animateColorAsState(s.accent, tween(900), label = "c1")
    val c2 by animateColorAsState(s.accent2, tween(900), label = "c2")
    val p by animateFloatAsState(s.progress, tween(900), label = "p")
    val transition = rememberInfiniteTransition(label = "fluid")
    val a by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(16000, easing = LinearEasing)),
        label = "a",
    )

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(36.dp))
            .background(pal.card)
            .drawBehind {
                val ang = a * 6.2831855f
                val w = size.width
                val hh = size.height
                val alpha1 = if (pal.dark) 0.55f else 0.40f
                val alpha2 = if (pal.dark) 0.45f else 0.32f

                val center1 = Offset(w * (0.25f + 0.12f * cos(ang)), hh * (0.30f + 0.15f * sin(ang)))
                val r1 = w * 0.70f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(c1.copy(alpha = alpha1), Color.Transparent),
                        center = center1,
                        radius = r1,
                    ),
                    radius = r1,
                    center = center1,
                )
                val center2 = Offset(w * (0.80f + 0.10f * sin(ang)), hh * (0.80f + 0.10f * cos(ang)))
                val r2 = w * 0.60f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(c2.copy(alpha = alpha2), Color.Transparent),
                        center = center2,
                        radius = r2,
                    ),
                    radius = r2,
                    center = center2,
                )
            }
            .padding(24.dp),
    ) {
        Text(
            s.pill,
            style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = pal.text),
            modifier = Modifier
                .clip(CircleShape)
                .background(pal.text.copy(alpha = 0.08f))
                .padding(horizontal = 12.dp, vertical = 6.dp),
        )
        Spacer(Modifier.height(14.dp))
        Text(
            s.headline,
            style = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = pal.text),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            s.timer,
            style = TextStyle(
                fontSize = 68.sp,
                fontWeight = FontWeight.SemiBold,
                color = pal.text,
                fontFeatureSettings = "tnum",
            ),
        )
        Text(
            s.caption,
            style = TextStyle(fontSize = 15.sp, color = pal.text.copy(alpha = 0.65f)),
        )
        Spacer(Modifier.height(18.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(pal.text.copy(alpha = 0.10f)),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(p.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(pal.text),
            )
        }
        if (s.footer != null) {
            Spacer(Modifier.height(14.dp))
            Text(
                s.footer,
                style = TextStyle(fontSize = 14.sp, color = pal.text.copy(alpha = 0.65f)),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// ---------- Day picker ----------

@Composable
private fun DayChips(selected: DayOfWeek, onSelect: (DayOfWeek) -> Unit) {
    val pal = LocalPal.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        WEEK_ORDER.forEach { d ->
            val sel = d == selected
            Box(
                Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(CircleShape)
                    .background(if (sel) pal.text else pal.card)
                    .clickable { onSelect(d) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    DAY_SHORT[d.value - 1],
                    style = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (sel) pal.bg else pal.text,
                    ),
                )
            }
        }
    }
}

// ---------- Lesson list ----------

@Composable
private fun LessonList(
    lessons: List<Lesson>,
    now: LocalTime,
    isToday: Boolean,
    currentNumber: Int?,
    accent: Color,
) {
    val pal = LocalPal.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(pal.card),
    ) {
        lessons.forEachIndexed { i, lesson ->
            val cur = isToday && currentNumber == lesson.number
            val done = isToday && now >= lesson.end
            if (i > 0) {
                Box(
                    Modifier
                        .padding(start = 68.dp)
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(pal.divider),
                )
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .alpha(if (done) 0.4f else 1f)
                    .background(if (cur) accent.copy(alpha = 0.16f) else Color.Transparent)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (cur) accent else pal.text.copy(alpha = 0.07f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "${lesson.number}",
                        style = TextStyle(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (cur) Color.White else pal.text,
                        ),
                    )
                }
                Spacer(Modifier.width(14.dp))
                Text(
                    lesson.name,
                    modifier = Modifier.weight(1f),
                    style = TextStyle(
                        fontSize = 16.sp,
                        fontWeight = if (cur) FontWeight.SemiBold else FontWeight.Medium,
                        color = pal.text,
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(10.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        lesson.start.format(TIME_FMT),
                        style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, color = pal.text),
                    )
                    Text(
                        lesson.end.format(TIME_FMT),
                        style = TextStyle(fontSize = 13.sp, color = pal.muted),
                    )
                }
            }
        }
    }
}
