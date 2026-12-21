package com.mascomow.data.local

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.mascomow.R
import com.mascomow.data.local.entity.DogSize
import com.mascomow.data.security.PasswordHasher

/**
 * Se ejecuta UNA sola vez, justo cuando Room crea la base de datos por primera vez,
 * e inserta los datos de ejemplo (usuarios, perros, valoraciones y quedadas).
 *
 * DECISIÓN: insertamos con SQL directo sobre `db` (síncrono) en vez de usar los DAOs.
 * Dentro de onCreate la clase MascomowDatabase aún no está construida, y así garantizamos
 * que los datos existen antes de que la app haga su primera consulta.
 */
class MockDataCallback : RoomDatabase.Callback() {

    override fun onCreate(db: SupportSQLiteDatabase) {
        super.onCreate(db)
        MockData.users.forEach { db.insertUser(it) }
        MockData.dogs.forEach { db.insertDog(it) }
        MockData.reviews.forEach { db.insertReview(it) }
        MockData.meetups.forEach { db.insertMeetup(it) }
        // Asistentes de ejemplo: cuentas reales de los datos iniciales, incluido el organizador.
        db.execSQL("INSERT INTO meetup_attendance SELECT m.id, d.ownerId FROM meetups m JOIN dogs d ON d.id = m.creatorDogId")
        db.execSQL("INSERT OR IGNORE INTO meetup_attendance SELECT m.id, u.id FROM meetups m CROSS JOIN users u WHERE u.id > 1 AND u.id <= m.id + 2")
    }

    // --- Inserciones: los nombres de tabla y columna coinciden con las entidades ---

    private fun SupportSQLiteDatabase.insertUser(user: MockUser) {
        val values = ContentValues().apply {
            put("id", user.id)
            put("name", user.name)
            put("email", user.email)
            put("passwordHash", PasswordHasher.hash(MockData.MOCK_PASSWORD))
        }
        insert("users", SQLiteDatabase.CONFLICT_ABORT, values)
    }

    private fun SupportSQLiteDatabase.insertDog(dog: MockDog) {
        val values = ContentValues().apply {
            put("id", dog.id)
            put("ownerId", dog.id) // el perro n es del usuario n
            put("name", dog.name)
            put("breed", dog.breed)
            put("size", dog.size.name) // igual que hace el TypeConverter
            put("latitude", dog.latitude)
            put("longitude", dog.longitude)
            put("geoX", com.mascomow.data.local.entity.GeoPoint.x(dog.latitude, dog.longitude))
            put("geoY", com.mascomow.data.local.entity.GeoPoint.y(dog.latitude, dog.longitude))
            put("geoZ", com.mascomow.data.local.entity.GeoPoint.z(dog.latitude))
            put("photoRes", dog.photoRes)
            put("photoName", "dog_photo_${dog.id}")
            putNull("photoUri")
        }
        insert("dogs", SQLiteDatabase.CONFLICT_ABORT, values)
    }

    private fun SupportSQLiteDatabase.insertReview(review: MockReview) {
        val values = ContentValues().apply {
            put("dogId", review.dogId)
            put("authorUserId", review.authorUserId)
            put("score", review.score)
            put("comment", review.comment)
        }
        insert("reviews", SQLiteDatabase.CONFLICT_ABORT, values)
    }

    private fun SupportSQLiteDatabase.insertMeetup(meetup: MockMeetup) {
        val values = ContentValues().apply {
            put("creatorDogId", meetup.creatorDogId)
            put("title", meetup.title)
            put("latitude", meetup.latitude)
            put("longitude", meetup.longitude)
            put("geoX", com.mascomow.data.local.entity.GeoPoint.x(meetup.latitude, meetup.longitude))
            put("geoY", com.mascomow.data.local.entity.GeoPoint.y(meetup.latitude, meetup.longitude))
            put("geoZ", com.mascomow.data.local.entity.GeoPoint.z(meetup.latitude))
            // Fecha relativa a hoy: así las quedadas siempre están en el futuro
            put("dateMillis", java.time.LocalDate.now().plusDays(meetup.inDays).atTime(meetup.atHour.toInt(), 0)
                .atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli())
            put("joined", 0)
        }
        insert("meetups", SQLiteDatabase.CONFLICT_ABORT, values)
    }
}

// Filas "de ejemplo" (no son entidades Room: solo agrupan los datos para leerlos mejor)
private class MockUser(val id: Long, val name: String, val email: String)
private class MockDog(
    val id: Long,
    val name: String,
    val breed: String,
    val size: DogSize,
    val latitude: Double,
    val longitude: Double,
    val photoRes: Int,
)
private class MockReview(val dogId: Long, val authorUserId: Long, val score: Int, val comment: String)
private class MockMeetup(
    val creatorDogId: Long,
    val title: String,
    val latitude: Double,
    val longitude: Double,
    val inDays: Long,
    val atHour: Long,
)

/**
 * Datos de ejemplo alrededor de Murcia (37.99, -1.13).
 * El usuario 1 (demo@mascomow.com / demo1234) es el de pruebas: su perro "Kira" es MEDIANO.
 * Todos los usuarios mock tienen la misma contraseña para poder probar con cualquiera.
 */
private object MockData {

    const val MOCK_PASSWORD = "demo1234"

    val users = listOf(
        MockUser(1, "Demo", "demo@mascomow.com"),
        MockUser(2, "Lucía Martínez", "lucia@mascomow.com"),
        MockUser(3, "Pablo Sánchez", "pablo@mascomow.com"),
        MockUser(4, "Marta Gil", "marta@mascomow.com"),
        MockUser(5, "Javier Ruiz", "javier@mascomow.com"),
        MockUser(6, "Elena Navarro", "elena@mascomow.com"),
        MockUser(7, "Sergio López", "sergio@mascomow.com"),
        MockUser(8, "Carmen Ortega", "carmen@mascomow.com"),
        MockUser(9, "Daniel Pérez", "daniel@mascomow.com"),
        MockUser(10, "Laura Campos", "laura@mascomow.com"),
        MockUser(11, "Andrés Molina", "andres@mascomow.com"),
        MockUser(12, "Rosa Fernández", "rosa@mascomow.com"),
    )

    // 4 pequeños, 5 medianos, 3 grandes
    val dogs = listOf(
        MockDog(1, "Kira", "Border Collie", DogSize.MEDIANO, 37.9922, -1.1307, R.drawable.dog_photo_1),
        MockDog(2, "Toby", "Beagle", DogSize.MEDIANO, 38.0185, -1.1695, R.drawable.dog_photo_2), // Espinardo
        MockDog(3, "Nala", "Cocker Spaniel", DogSize.MEDIANO, 37.9477, -1.1744, R.drawable.dog_photo_3), // El Palmar
        MockDog(4, "Rocky", "Bulldog Francés", DogSize.PEQUENO, 38.0053, -1.1137, R.drawable.dog_photo_4), // Churra
        MockDog(5, "Coco", "Yorkshire Terrier", DogSize.PEQUENO, 37.9690, -1.2120, R.drawable.dog_photo_5), // Alcantarilla
        MockDog(6, "Thor", "Pastor Alemán", DogSize.GRANDE, 38.0540, -1.2090, R.drawable.dog_photo_6), // Molina de Segura
        MockDog(7, "Lola", "Labrador", DogSize.GRANDE, 37.9560, -1.0910, R.drawable.dog_photo_7), // Beniaján
        MockDog(8, "Bruno", "Boxer", DogSize.MEDIANO, 37.9996, -1.1005, R.drawable.dog_photo_8), // Puente Tocinos
        MockDog(9, "Mia", "Chihuahua", DogSize.PEQUENO, 37.9420, -1.1370, R.drawable.dog_photo_9), // La Alberca
        MockDog(10, "Max", "Golden Retriever", DogSize.GRANDE, 38.0300, -1.1300, R.drawable.dog_photo_10), // Santo Ángel
        MockDog(11, "Luna", "Carlino", DogSize.PEQUENO, 38.0140, -1.0900, R.drawable.dog_photo_11), // Cabezo de Torres
        MockDog(12, "Rex", "Podenco", DogSize.MEDIANO, 37.9340, -1.2100, R.drawable.dog_photo_12), // Sangonera la Verde
    )

    // authorUserId nunca coincide con el dueño del perro valorado
    val reviews = listOf(
        // Kira (1): muy sociable
        MockReview(1, 2, 5, "Juega con todos y es muy educada."),
        MockReview(1, 3, 5, "Le encantan los otros perros, cero problemas."),
        MockReview(1, 4, 4, "Algo enérgica, pero muy simpática."),
        // Toby (2): muy sociable
        MockReview(2, 1, 5, "Un trozo de pan, se hizo amigo de todos."),
        MockReview(2, 5, 4, "Muy buen compañero de paseo."),
        MockReview(2, 6, 5, "Siempre quiere jugar, súper sociable."),
        // Nala (3): sociable
        MockReview(3, 1, 4, "Tranquila y amable con perros nuevos."),
        MockReview(3, 7, 3, "Al principio tarda en confiar."),
        MockReview(3, 8, 4, "Buena compañera de juegos."),
        // Rocky (4): reservado
        MockReview(4, 2, 2, "Le molestan los perros que se acercan rápido."),
        MockReview(4, 9, 3, "Con calma se lleva bien."),
        MockReview(4, 10, 2, "Prefiere ir a su aire."),
        // Coco (5): muy sociable
        MockReview(5, 3, 5, "Pequeña pero valiente, le encanta jugar."),
        MockReview(5, 4, 5, "Adorable con todos."),
        MockReview(5, 11, 4, "Muy cariñosa con otros perros."),
        // Thor (6): sociable
        MockReview(6, 2, 4, "Grande pero muy dócil."),
        MockReview(6, 12, 3, "Hay que presentarlo con calma."),
        MockReview(6, 5, 4, "Cuida a los perros más pequeños."),
        // Lola (7): muy sociable
        MockReview(7, 1, 5, "La reina del parque, todos la quieren."),
        MockReview(7, 6, 5, "Juega a pelota con cualquiera."),
        MockReview(7, 8, 5, "Imposible no llevarse bien con ella."),
        MockReview(7, 9, 4, "Muy alegre y obediente."),
        // Bruno (8): reservado
        MockReview(8, 1, 2, "Se pone nervioso con perros desconocidos."),
        MockReview(8, 3, 3, "Mejor presentarlo de uno en uno."),
        MockReview(8, 12, 2, "Gruñó un poco al principio."),
        // Mia (9): sociable
        MockReview(9, 4, 4, "Pequeñita y muy simpática."),
        MockReview(9, 5, 3, "Ladra mucho al llegar, luego se calma."),
        MockReview(9, 10, 4, "Buena con perros de su tamaño."),
        // Max (10): muy sociable
        MockReview(10, 2, 5, "Un trozo de pan enorme."),
        MockReview(10, 7, 5, "Siempre en movimiento y con ganas de jugar."),
        MockReview(10, 11, 4, "Muy cariñoso, a veces demasiado efusivo."),
        // Luna (11): sociable
        MockReview(11, 4, 3, "Algo tímida al principio."),
        MockReview(11, 9, 4, "Se lleva bien con los suyos."),
        MockReview(11, 12, 3, "Tranquila, no busca pelea."),
        // Rex (12): sociable
        MockReview(12, 1, 4, "Corre sin parar, buen compañero."),
        MockReview(12, 2, 3, "Independiente pero no problemático."),
        MockReview(12, 8, 4, "Muy ágil y juguetón."),
    )

    val meetups = listOf(
        MockMeetup(1, "Paseo por el Malecón", 37.9870, -1.1330, inDays = 1, atHour = 10),
        MockMeetup(3, "Pastando en el Jardín de Floridablanca", 37.9875, -1.1290, inDays = 2, atHour = 18),
        MockMeetup(7, "Carrera en Carrascoy", 37.9170, -1.1360, inDays = 3, atHour = 9),
        MockMeetup(10, "Tarde de pelota en Espinardo", 38.0170, -1.1650, inDays = 5, atHour = 17),
        MockMeetup(2, "Ruta suave por el Cabezo de Torres", 38.0120, -1.0950, inDays = 6, atHour = 11),
        MockMeetup(12, "Paseo largo hasta Alcantarilla", 37.9690, -1.2100, inDays = 8, atHour = 8),
    )
}
