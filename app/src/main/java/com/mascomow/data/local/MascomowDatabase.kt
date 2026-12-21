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
    ],
    version = 2,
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

        private const val DATABASE_NAME = "mascomow.db"

        /** Construye la base de datos; la primera vez que se crea, el callback inserta los datos mock. */
        fun create(context: Context): MascomowDatabase =
            Room.databaseBuilder(context, MascomowDatabase::class.java, DATABASE_NAME)
                .addMigrations(MIGRATION_1_2)
                .addCallback(MockDataCallback())
                .build()
    }
}
