package com.bybakiw.ustek

import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.*
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import java.time.*
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

val navy = Color(0xFF10294B)
val green = Color(0xFF007456)
val mint = Color(0xFF71EAC1)
val orange = Color(0xFFFFA534)
val red = Color(0xFFC43F50)
val grey = Color(0xFF64748B)
val wide = Modifier.fillMaxWidth()

fun money(value: Double) = "%,.2f ₺".format(tr, value)

fun hours(m: Int) =
    (if (m < 0) "−" else "") +
        kotlin.math.abs(m).let { "${it/60} sa" + if (it % 60 == 0) "" else " ${it%60} dk" }

fun LocalDate.label() = format(DateTimeFormatter.ofPattern("d MMMM yyyy • EEEE", tr))

class MainActivity : ComponentActivity() {
    private val vm by viewModels<MesaiModel>()
    private var openToday by mutableStateOf(false)
    private var allowed by mutableStateOf(false)
    private var exact by mutableStateOf(false)
    private val permission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { allowed = it }

    override fun onResume() {
        super.onResume()
        allowed = getSystemService(NotificationManager::class.java).areNotificationsEnabled()
        exact = Reminder.exact(this)
        Reminder.schedule(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openToday = intent.action == Reminder.OPEN
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) openToday = intent.action == Reminder.OPEN
        setContent {
            val dark = isSystemInDarkTheme()
            MaterialTheme(
                colorScheme =
                    if (dark)
                        darkColorScheme(
                            primary = mint,
                            onPrimary = navy,
                            background = Color(0xFF091728),
                            surface = Color(0xFF14253B),
                            onSurface = Color.White,
                        )
                    else
                        lightColorScheme(
                            primary = green,
                            onPrimary = Color.White,
                            background = Color(0xFFF3F6FA),
                            surface = Color.White,
                            onSurface = navy,
                            onBackground = navy,
                        )
            ) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val data by vm.state.collectAsState()
                    data?.let { state ->
                        var date by rememberSaveable { mutableStateOf<String?>(null) }
                        var settings by rememberSaveable { mutableStateOf(false) }
                        var today by remember { mutableStateOf(LocalDate.now()) }
                        LaunchedEffect(Unit) {
                            while (true) {
                                today = LocalDate.now()
                                delay(30000)
                            }
                        }
                        fun select(d: LocalDate) {
                            vm.month.value = YearMonth.from(d)
                            date = d.toString()
                            settings = false
                        }
                        LaunchedEffect(openToday) {
                            if (openToday) {
                                select(LocalDate.now())
                                openToday = false
                            }
                        }
                        val p = state.profile
                        BackHandler(p != null && (settings || date != null)) {
                            settings = false
                            date = null
                        }
                        key(settings, date, p == null) {
                            Column(
                                Modifier.safeDrawingPadding()
                                    .imePadding()
                                    .verticalScroll(rememberScrollState())
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Brand(
                                    if (settings || date != null || p == null) null
                                    else {
                                        { settings = true }
                                    }
                                )
                                if (p == null || settings) {
                                    ProfileForm(
                                        p,
                                        allowed,
                                        exact,
                                        { settings = false },
                                        { alarm ->
                                            val i =
                                                if (alarm)
                                                    Intent(
                                                        Settings
                                                            .ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                                        Uri.parse("package:$packageName"),
                                                    )
                                                else
                                                    Intent(
                                                            Settings
                                                                .ACTION_APP_NOTIFICATION_SETTINGS
                                                        )
                                                        .putExtra(
                                                            Settings.EXTRA_APP_PACKAGE,
                                                            packageName,
                                                        )
                                            runCatching { startActivity(i) }
                                                .onFailure {
                                                    startActivity(
                                                        Intent(
                                                            Settings
                                                                .ACTION_APPLICATION_DETAILS_SETTINGS,
                                                            Uri.parse("package:$packageName"),
                                                        )
                                                    )
                                                }
                                        },
                                    ) { profile ->
                                        vm.save(profile)
                                        if (
                                            profile.reminders &&
                                                !allowed &&
                                                Build.VERSION.SDK_INT >= 33
                                        )
                                            permission.launch(
                                                android.Manifest.permission.POST_NOTIFICATIONS
                                            )
                                        settings = false
                                    }
                                } else if (date != null) {
                                    val d = LocalDate.parse(date)
                                    if (YearMonth.from(d) == state.month)
                                        Editor(d, p, state, vm) { date = null }
                                } else {
                                    Home(state, p, today, { vm.month.value = it }, ::select)
                                }
                                Text(
                                    "made by bybakiw",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Brand(settings: (() -> Unit)?) {
    Row(wide, verticalAlignment = Alignment.CenterVertically) {
        Image(
            painterResource(R.drawable.mark),
            null,
            Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)),
        )
        Column(Modifier.padding(start = 10.dp).weight(1f)) {
            Text("ÜSTEK", fontSize = 21.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            Text(
                "MESAİ HESAPLAYICI",
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        if (settings != null) OutlinedButton(settings) { Text("Ayarlar") }
    }
}

@Composable
fun Panel(body: @Composable ColumnScope.() -> Unit) {
    Surface(wide, shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface) {
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = body,
        )
    }
}

@Composable
fun Line(label: String, value: String) {
    Row(wide, verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), fontSize = 14.sp)
        Text(value, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}

@Composable
fun Title(s: String) =
    Text(s, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

@Composable
fun Home(
    s: Dashboard,
    p: Profile,
    today: LocalDate,
    move: (YearMonth) -> Unit,
    select: (LocalDate) -> Unit,
) {
    val m = s.month
    val month =
        m.format(DateTimeFormatter.ofPattern("MMMM yyyy", tr)).replaceFirstChar { it.titlecase(tr) }
    Row(wide, Arrangement.SpaceBetween, Alignment.CenterVertically) {
        TextButton({ move(m.minusMonths(1)) }) { Text("‹", fontSize = 28.sp) }
        Title(month)
        TextButton({ move(m.plusMonths(1)) }) { Text("›", fontSize = 28.sp) }
    }
    Surface(wide, shape = RoundedCornerShape(24.dp), color = navy, contentColor = Color.White) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Merhaba, ${p.name}", fontWeight = FontWeight.Bold)
            Text("Mesai dahil tahmini maaş", color = Color(0xFFCDDBEF), fontSize = 14.sp)
            Text(
                money(p.salary + s.pay),
                fontWeight = FontWeight.Bold,
                fontSize = 29.sp,
                color = mint,
            )
            HorizontalDivider(color = Color.White.copy(alpha = .2f))
            Line("Aylık maaş", money(p.salary))
            Line("Mesai ücreti", money(s.pay))
        }
    }
    Panel {
        Line("Normal mesai (net)", hours(s.normal))
        Line("Pazar / özel gün", hours(s.special))
        Line("Eksik çalışma", hours(s.missing))
    }
    Button({ select(today) }, wide.heightIn(min = 52.dp)) { Text("＋  Bugünün mesaisini gir") }
    Panel {
        Line("Aylık takvim", "${s.entries.size} kayıt")
        val offset = m.atDay(1).dayOfWeek.value - 1
        Row(wide) {
            for (day in "Pzt Sal Çar Per Cum Cmt Paz".split(" ")) Box(
                Modifier.weight(1f),
                Alignment.Center,
            ) {
                Text(day, fontSize = 12.sp)
            }
        }
        for (week in 0 until (offset + m.lengthOfMonth() + 6) / 7) {
            Row(wide, Arrangement.spacedBy(4.dp)) {
                repeat(7) { col ->
                    val n = week * 7 + col - offset + 1
                    if (n !in 1..m.lengthOfMonth()) Spacer(Modifier.weight(1f))
                    else {
                        val d = m.atDay(n)
                        val e = s.entries[d.toString()]
                        val color =
                            when {
                                d > today -> grey
                                col == 6 ||
                                    s.holidayAt(d) != null ||
                                    (e != null && e.kind != Kind.NORMAL) -> orange
                                e != null -> green
                                d == today || (col == 5 && p.nightAt(d)) -> grey
                                else -> red
                            }
                        val shape = RoundedCornerShape(10.dp)
                        Box(
                            Modifier.weight(1f)
                                .height(42.dp)
                                .clip(shape)
                                .background(color.copy(alpha = .18f))
                                .then(
                                    if (d == today)
                                        Modifier.border(
                                            2.dp,
                                            MaterialTheme.colorScheme.primary,
                                            shape,
                                        )
                                    else Modifier
                                )
                                .clickable { select(d) },
                            Alignment.Center,
                        ) {
                            Text("$n", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Box(
                                Modifier.align(Alignment.BottomCenter)
                                    .padding(bottom = 4.dp)
                                    .size(if (e != null) 14.dp else 5.dp, 4.dp)
                                    .background(color, CircleShape)
                            )
                        }
                    }
                }
            }
        }
        for (pair in
            listOf(
                    green to "Kayıtlı",
                    red to "Giriş eksik",
                    orange to "Pazar / tatil",
                    grey to "Diğer",
                )
                .chunked(2)) {
            Row(wide) {
                pair.forEach { (color, name) ->
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(9.dp).background(color, CircleShape))
                        Text("  $name", fontSize = 12.sp)
                    }
                }
            }
        }
        for (i in 1..m.lengthOfMonth()) {
            val d = m.atDay(i)
            s.holidayAt(d)?.let {
                Text(
                    "$i • ${it.name}" + if (it.half) " (13:00)" else "",
                    Modifier.clickable { select(d) },
                    fontSize = 13.sp,
                )
            }
        }
        if (m.year !in 2019..2036) Text("Bu yıl için dinî tatilleri takvimden ekleyin.")
    }
}
