package com.bybakiw.ustek

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun Toggle(text: String, value: Boolean, change: (Boolean) -> Unit) {
    Row(wide, verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f))
        Switch(value, change)
    }
}

@Composable
fun Field(
    label: String,
    value: String,
    mod: Modifier = wide,
    type: KeyboardType = KeyboardType.Text,
    error: Boolean = false,
    change: (String) -> Unit,
) {
    OutlinedTextField(
        value,
        change,
        mod,
        label = { Text(label, fontSize = 13.sp) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = type),
        isError = error,
    )
}

@Composable
fun Times(a: String, b: String, onA: (String) -> Unit, onB: (String) -> Unit) {
    Row(wide, Arrangement.spacedBy(10.dp)) {
        Field("Başlangıç", a, Modifier.weight(1f), KeyboardType.Text, parse(a) == null, onA)
        Field("Bitiş", b, Modifier.weight(1f), KeyboardType.Text, parse(b) == null, onB)
    }
}

@Composable
fun ProfileForm(
    old: Profile?,
    allowed: Boolean,
    exact: Boolean,
    cancel: () -> Unit,
    permissions: (Boolean) -> Unit,
    save: (Profile) -> Unit,
) {
    val p = remember { old ?: Profile() }
    var name by rememberSaveable { mutableStateOf(p.name) }
    var salary by rememberSaveable {
        mutableStateOf(old?.salary?.let { "%.2f".format(tr, it) } ?: "")
    }
    var night by rememberSaveable { mutableStateOf(p.night) }
    var reminders by rememberSaveable { mutableStateOf(p.reminders) }
    val format =
        DateTimeFormatter.ofPattern("dd.MM.uuuu", tr)
            .withResolverStyle(java.time.format.ResolverStyle.STRICT)
    var anchor by rememberSaveable { mutableStateOf(LocalDate.parse(p.anchor).format(format)) }
    val date = runCatching { LocalDate.parse(anchor, format) }.getOrNull()
    val amount = salary.replace(',', '.').toDoubleOrNull()
    val rules = p.rules()
    var base by rememberSaveable { mutableStateOf(rules.eveBase.toString()) }
    var fields by rememberSaveable {
        mutableStateOf(ArrayList(rules.spans().flatMap { listOf(clock(it.start), clock(it.end)) }))
    }
    val spans = fields.chunked(2).map { (a, b) -> Span(parse(a) ?: 0, parse(b) ?: 0) }
    val valid =
        name.isNotBlank() &&
            amount != null &&
            amount > 0 &&
            amount.isFinite() &&
            date != null &&
            fields.all { parse(it) != null } &&
            spans.take(3).all { it.duration > 0 } &&
            base.toIntOrNull() in 0..780
    Title(if (old == null) "Hoş geldin" else "Ayarlar")
    Panel {
        if (old == null) Text("Bilgilerin yalnızca bu cihazda saklanır.")
        Field("Adın", name) { name = it }
        Field("Aylık maaş (₺)", salary, type = KeyboardType.Decimal) {
            if (it.matches(Regex("[0-9]{0,10}([.,][0-9]{0,2})?"))) salary = it
        }
        Field("Başlangıç tarihi (GG.AA.YYYY)", anchor, error = date == null) { anchor = it }
        Toggle("Başlangıç haftası • " + if (night) "Gece" else "Gündüz", night) { night = it }
        Text("Vardiya her pazartesi değişir. Gece haftasında cumartesi tatildir.", fontSize = 13.sp)
    }
    if (old != null)
        Panel {
            Title("Vardiyalar ve molalar")
            Text(
                "Saatleri 08:00 biçiminde gir. Molayı kapatmak için iki saati aynı yap.",
                fontSize = 13.sp,
            )
            listOf(
                    "Gündüz • normal taban",
                    "Gece • normal taban",
                    "Gündüz cumartesi",
                    "Gündüz molası",
                    "Gece molası",
                    "Pazar / özel gün molası",
                    "Arefe molası",
                )
                .forEachIndexed { i, label ->
                    Text(label)
                    fun edit(index: Int, v: String) {
                        fields = ArrayList(fields).apply { set(index, v) }
                    }
                    Times(
                        fields[i * 2],
                        fields[i * 2 + 1],
                        { edit(i * 2, it) },
                        { edit(i * 2 + 1, it) },
                    )
                }
            Field(
                "Arefe tabanı (0–780 dakika)",
                base,
                type = KeyboardType.Number,
                error = base.toIntOrNull() !in 0..780,
            ) {
                base = it
            }
            Text("Yeni kurallar yeni veya tekrar kaydedilen günlere uygulanır.", fontSize = 13.sp)
        }
    Panel {
        Toggle("22:00 hatırlatması", reminders) { reminders = it }
        if (reminders && old != null) {
            if (!allowed) TextButton({ permissions(false) }) { Text("Bildirim iznini aç") }
            if (!exact) {
                Text("Kesin alarm izni olmadan hatırlatma gecikebilir.")
                TextButton({ permissions(true) }) { Text("Alarm iznini yönet") }
            }
        }
    }
    if (!valid && old != null)
        Text(
            "Adı, maaşı, tarih ve saat aralıklarını kontrol et.",
            color = MaterialTheme.colorScheme.error,
        )
    Button(
        {
            val r =
                Rules(
                    spans[0],
                    spans[1],
                    spans[2],
                    spans[3],
                    spans[4],
                    spans[5],
                    spans[6],
                    base.toInt(),
                )
            save(
                Profile(
                    name = name.trim(),
                    salary = amount!!,
                    anchor = date.toString(),
                    night = night,
                    schedule = encode(r),
                    reminders = reminders,
                )
            )
        },
        wide,
        enabled = valid,
    ) {
        Text(if (old == null) "Başla" else "Ayarları kaydet")
    }
    if (old != null) TextButton(cancel) { Text("Vazgeç") }
}

@Composable
fun Editor(d: LocalDate, p: Profile, s: Dashboard, vm: MesaiModel, close: () -> Unit) {
    val key = d.toString()
    val entry = s.entries[key]
    val holiday = s.holidayAt(d)
    val rules = p.rules()
    var night by rememberSaveable { mutableStateOf(entry?.night ?: p.nightAt(d)) }
    fun shift(n: Boolean) =
        when {
            n -> rules.night
            d.dayOfWeek.value == 6 -> rules.saturday
            else -> rules.day
        }
    fun suggested(h: Holiday?) =
        when {
            d.dayOfWeek.value == 7 -> Kind.SPECIAL
            h?.half == true -> Kind.EVE
            h != null -> Kind.SPECIAL
            else -> Kind.NORMAL
        }
    var kind by rememberSaveable { mutableStateOf(entry?.kind ?: suggested(holiday)) }
    var a by rememberSaveable { mutableStateOf(clock(entry?.start ?: shift(night).start)) }
    var b by rememberSaveable { mutableStateOf(clock(entry?.end ?: shift(night).end)) }
    var confirm by rememberSaveable { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf(holiday?.name ?: "") }
    var half by rememberSaveable { mutableStateOf(holiday?.half ?: false) }
    val start = parse(a)
    val end = parse(b)
    TextButton(close) { Text("‹  Takvime dön") }
    Title(d.label())
    Panel {
        Text(
            holiday?.name
                ?: if (d.dayOfWeek.value == 7) "Pazar"
                else if (night && d.dayOfWeek.value == 6) "Cumartesi tatili" else "Çalışma günü"
        )
        TextButton({ editing = !editing }) {
            Text(if (editing) "Kapat" else "Tatil ekle / düzenle")
        }
        if (editing) {
            Field("Tatil adı", name) { name = it }
            Toggle("Yarım gün • 13:00 sonrası", half) { half = it }
            fun update(h: Holiday?) {
                vm.save(DayEdit(key, h?.name ?: "", h?.half ?: false))
                kind = suggested(h)
                name = h?.name ?: ""
                half = h?.half ?: false
                editing = false
            }
            Button({ update(Holiday(name.trim(), half)) }, enabled = name.isNotBlank()) {
                Text("Tatili kaydet")
            }
            if (holiday != null) TextButton({ update(null) }) { Text("Tatili kaldır") }
            TextButton({ update(holiday(d)) }) { Text("Varsayılanı geri getir") }
        }
    }
    Panel {
        Toggle(if (night) "Gece vardiyası" else "Gündüz vardiyası", night) {
            night = it
            if (entry == null) {
                a = clock(shift(it).start)
                b = clock(shift(it).end)
            }
        }
        Kind.entries.forEach { k ->
            Row(wide.clickable { kind = k }, verticalAlignment = Alignment.CenterVertically) {
                RadioButton(kind == k, { kind = k })
                Text(k.title, fontSize = 14.sp)
            }
        }
        Text("Gerçek giriş ve çıkış • SS:DD")
        Times(a, b, { a = it }, { b = it })
        if (start != null && end != null && start != end) {
            val work = Span(start, end)
            val result = calculate(work, night, kind, rules)
            val from = (start + 29) / 30 * 30
            val until = (start + work.duration) / 30 * 30
            if (end < start) Text("Çıkış ertesi gün.")
            Line("Hesaplanan", if (until <= from) "0 dk" else clock(from) + " – " + clock(until))
            Line("Mola", hours(result.pause))
            Line("Normal", hours(result.normal))
            Line("Özel", hours(result.special))
            Line("Mesai ücreti", money(result.pay(p.salary)))
            if (entry != null && (entry.normal != result.normal || entry.special != result.special))
                Text("Önceki kayıt • ${hours(entry.normal)} normal, ${hours(entry.special)} özel")
            Button(
                {
                    vm.save(
                        Entry(
                            key,
                            start,
                            end,
                            night,
                            kind,
                            result.normal,
                            result.special,
                            result.pause,
                        )
                    )
                    close()
                },
                wide,
            ) {
                Text(if (entry == null) "Mesaiyi kaydet" else "Kaydı güncelle")
            }
        } else Text("İki farklı saat girin. Örnek 08:00 ve 16:00.")
        if (entry != null)
            TextButton({ confirm = true }) {
                Text("Kaydı sil", color = MaterialTheme.colorScheme.error)
            }
    }
    if (confirm && entry != null)
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Günlük kayıt silinsin mi?") },
            confirmButton = {
                TextButton({
                    vm.delete(entry)
                    close()
                }) {
                    Text("Sil")
                }
            },
            dismissButton = { TextButton({ confirm = false }) { Text("Vazgeç") } },
        )
}
