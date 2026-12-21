package com.mascomow.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.mascomow.data.local.dao.DogDao
import com.mascomow.data.local.dao.MeetupDao
import com.mascomow.data.local.dao.ReviewDao
import com.mascomow.data.local.dao.UserDao
import com.mascomow.data.local.entity.DogEntity
import com.mascomow.data.local.entity.MeetupEntity
import com.mascomow.data.local.entity.ReviewEntity
import com.mascomow.data.local.entity.UserEntity

/**
 * Base de datos Room de la app (SQLite). Declara las tablas (entities) y expone un DAO por tabla.
 * Room genera la implementación en compilación (KSP). Se crea una sola vez y se inyecta con Koin.
 *
 * La migración 1 → 2 conserva cuentas, perfiles, valoraciones y quedadas.
 * Las fotos se identifican por nombre estable, no por el entero R de una compilación.
 */
@Database(
    entities = [
        UserEntity::class,
        DogEntity::class,
        ReviewEntity::class,
        MeetupEntity::class,
        com.mascomow.data.local.entity.MeetupAttendance::class,
    ],
    version = 4,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class MascomowDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun dogDao(): DogDao
    abstract fun reviewDao(): ReviewDao
    abstract fun meetupDao(): MeetupDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE dogs ADD COLUMN photoName TEXT NOT NULL DEFAULT 'dog_photo_1'")
                db.execSQL("ALTER TABLE dogs ADD COLUMN photoUri TEXT")
                // Solo los doce perros originales; las cuentas creadas conservan una foto por defecto.
                db.execSQL("UPDATE dogs SET photoName = 'dog_photo_' || id WHERE id BETWEEN 1 AND 12 AND ownerId = id")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                for (table in listOf("dogs", "meetups")) {
                    for (column in listOf("geoX", "geoY", "geoZ")) {
                        db.execSQL("ALTER TABLE $table ADD COLUMN $column REAL NOT NULL DEFAULT 0")
                    }
                    db.query("SELECT id, latitude, longitude FROM $table").use { cursor ->
                        while (cursor.moveToNext()) {
                            val lat = cursor.getDouble(1)
                            val lon = cursor.getDouble(2)
                            db.execSQL("UPDATE $table SET geoX = ?, geoY = ?, geoZ = ? WHERE id = ?",
                                arrayOf<Any>(com.mascomow.data.local.entity.GeoPoint.x(lat, lon),
                                    com.mascomow.data.local.entity.GeoPoint.y(lat, lon),
                                    com.mascomow.data.local.entity.GeoPoint.z(lat), cursor.getLong(0)))
                        }
                    }
                }
                db.execSQL("""CREATE TABLE IF NOT EXISTS meetup_attendance (
                    meetupId INTEGER NOT NULL, userId INTEGER NOT NULL,
                    PRIMARY KEY(meetupId, userId),
                    FOREIGN KEY(meetupId) REFERENCES meetups(id) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(userId) REFERENCES users(id) ON UPDATE NO ACTION ON DELETE CASCADE)""")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_meetup_attendance_userId ON meetup_attendance(userId)")
                db.execSQL("INSERT INTO meetup_attendance SELECT m.id, d.ownerId FROM meetups m JOIN dogs d ON d.id = m.creatorDogId")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE meetups ADD COLUMN photoUri TEXT")
                db.execSQL("ALTER TABLE meetups ADD COLUMN locationLabel TEXT")
            }
        }

        private const val DATABASE_NAME = "mascomow.db"

        /** Construye la base de datos; la primera vez que se crea, el callback inserta los datos mock. */
        fun create(context: Context): MascomowDatabase =
            Room.databaseBuilder(context, MascomowDatabase::class.java, DATABASE_NAME)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .addCallback(MockDataCallback())
                .build()
    }
}
