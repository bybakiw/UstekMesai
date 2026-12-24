package com.bybakiw.ustek

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.*
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@Entity
data class Profile(
    @PrimaryKey val id: Int = 1,
    val name: String = "",
    val salary: Double = 0.0,
    val anchor: String = LocalDate.now().toString(),
    val night: Boolean = false,
    val schedule: String = encode(Rules()),
    val reminders: Boolean = true,
) {
    fun nightAt(d: LocalDate) = nightOn(d, LocalDate.parse(anchor), night)

    fun rules(): Rules {
        val values = schedule.split(",").map(String::toInt)
        fun span(i: Int) = Span(values[i * 2], values[i * 2 + 1])
        return Rules(span(0), span(1), span(2), span(3), span(4), span(5), span(6), values.last())
    }
}

fun encode(r: Rules) =
    (r.spans().flatMap { listOf(it.start, it.end) } + r.eveBase).joinToString(",")

@Entity
data class Entry(
    @PrimaryKey val date: String,
    val start: Int,
    val end: Int,
    val night: Boolean,
    val kind: Kind,
    val normal: Int,
    val special: Int,
    val pause: Int,
)

@Entity data class DayEdit(@PrimaryKey val date: String, val name: String, val half: Boolean)

@Dao
interface Records {
    @Query("SELECT * FROM Profile WHERE id=1") fun profile(): Flow<Profile?>

    @Query("SELECT * FROM Entry WHERE date LIKE :prefix")
    fun month(prefix: String): Flow<List<Entry>>

    @Query("SELECT * FROM DayEdit") fun edits(): Flow<List<DayEdit>>

    @Upsert suspend fun save(p: Profile)

    @Upsert suspend fun save(e: Entry)

    @Upsert suspend fun save(h: DayEdit)

    @Delete suspend fun delete(e: Entry)
}

@Database(
    entities = [Profile::class, Entry::class, DayEdit::class],
    version = 1,
    exportSchema = false,
)
abstract class LocalDb : RoomDatabase() {
    abstract fun records(): Records
}

data class Dashboard(
    val profile: Profile?,
    val month: YearMonth,
    val entries: Map<String, Entry>,
    val edits: Map<String, DayEdit>,
) {
    fun holidayAt(d: LocalDate): Holiday? {
        val edit = edits[d.toString()] ?: return holiday(d)
        return if (edit.name.isBlank()) null else Holiday(edit.name, edit.half)
    }

    val normal = entries.values.sumOf { it.normal }
    val missing = entries.values.sumOf { maxOf(0, -it.normal) }
    val special = entries.values.sumOf { it.special }
    val pay = Result(normal, special).pay(profile?.salary ?: 0.0)
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class MesaiModel(app: Application) : AndroidViewModel(app) {
    private val db = Room.databaseBuilder(app, LocalDb::class.java, "mesai.db").build()
    private val dao = db.records()
    val month = MutableStateFlow(YearMonth.now())
    val state =
        month
            .flatMapLatest { m ->
                combine(dao.profile(), dao.month("$m-%"), dao.edits()) { p, rows, days ->
                    Dashboard(p, m, rows.associateBy { it.date }, days.associateBy { it.date })
                }
            }
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun save(p: Profile) =
        viewModelScope.launch {
            dao.save(p)
            Reminder.configure(getApplication(), p.reminders)
        }

    fun save(e: Entry) = viewModelScope.launch { dao.save(e) }

    fun save(h: DayEdit) = viewModelScope.launch { dao.save(h) }

    fun delete(e: Entry) = viewModelScope.launch { dao.delete(e) }
}
