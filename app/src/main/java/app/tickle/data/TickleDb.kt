package app.tickle.data

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [Item::class, DayEntry::class],
    version = 2,
    autoMigrations = [
        // 2: items.onlyDate for one-time items.
        AutoMigration(from = 1, to = 2),
    ],
)
@TypeConverters(Converters::class)
abstract class TickleDb : RoomDatabase() {
    abstract fun dao(): TickleDao

    companion object {
        fun create(context: Context): TickleDb =
            Room.databaseBuilder(context, TickleDb::class.java, "tickle.db").build()
    }
}
