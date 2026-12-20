package com.mascomow.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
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
 * DECISIÓN: exportSchema = false y sin migraciones, porque los datos son mock
 * y al subir de versión basta con reinstalar la app.
 */
@Database(
    entities = [
        UserEntity::class,
        DogEntity::class,
        ReviewEntity::class,
        MeetupEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class MascomowDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun dogDao(): DogDao
    abstract fun reviewDao(): ReviewDao
    abstract fun meetupDao(): MeetupDao

    companion object {
        private const val DATABASE_NAME = "mascomow.db"

        /** Construye la base de datos; la primera vez que se crea, el callback inserta los datos mock. */
        fun create(context: Context): MascomowDatabase =
            Room.databaseBuilder(context, MascomowDatabase::class.java, DATABASE_NAME)
                .addCallback(MockDataCallback())
                .build()
    }
}
