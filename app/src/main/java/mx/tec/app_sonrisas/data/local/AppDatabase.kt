package mx.tec.app_sonrisas.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""CREATE TABLE asistencias_new (
            client_uuid TEXT NOT NULL, server_id INTEGER, employee_id INTEGER NOT NULL,
            status TEXT NOT NULL, registered_by INTEGER, registered_at TEXT NOT NULL,
            occurred_at TEXT NOT NULL, work_date TEXT NOT NULL, reason TEXT,
            sync INTEGER NOT NULL, PRIMARY KEY(client_uuid))""")
        db.execSQL("""INSERT INTO asistencias_new SELECT client_uuid, server_id, employee_id,
            status, registered_by, registered_at, occurred_at, work_date, reason, sync FROM asistencias""")
        db.execSQL("DROP TABLE asistencias")
        db.execSQL("ALTER TABLE asistencias_new RENAME TO asistencias")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_asistencias_employee_id ON asistencias(employee_id)")
    }
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""CREATE TABLE asistencias_new (
            client_uuid TEXT NOT NULL, server_id INTEGER, employee_id INTEGER NOT NULL,
            status TEXT NOT NULL, registered_by INTEGER, registered_at TEXT NOT NULL,
            occurred_at TEXT NOT NULL, work_date TEXT NOT NULL, reason TEXT,
            sync INTEGER NOT NULL, PRIMARY KEY(client_uuid))""")
        db.execSQL("""INSERT INTO asistencias_new SELECT client_uuid, server_id, employee_id,
            status, registered_by, registered_at, occurred_at, work_date, reason, sync FROM asistencias""")
        db.execSQL("DROP TABLE asistencias")
        db.execSQL("ALTER TABLE asistencias_new RENAME TO asistencias")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_asistencias_employee_id ON asistencias(employee_id)")
    }
}

@Database(
    entities = [EmpleadoLocal::class, AsistenciaLocal::class],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun empleadoDao(): EmpleadoDao
    abstract fun asistenciaDao(): AsistenciaDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "estancia.db"
                )
                    .addMigrations(MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
