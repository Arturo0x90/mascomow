package com.mascomow.data.repository

import androidx.sqlite.db.SupportSQLiteProgram
import com.mascomow.data.local.entity.GeoPoint
import com.mascomow.device.UserLocation
import junit.framework.TestCase
import java.sql.Connection
import java.sql.DriverManager

/** Execute the production queries against SQLite, including large fallback result sets. */
class PageQueryTest : TestCase() {
    private lateinit var db: Connection

    override fun setUp() {
        db = DriverManager.getConnection("jdbc:sqlite::memory:")
        db.createStatement().use { sql ->
            sql.execute("CREATE TABLE dogs(id INTEGER PRIMARY KEY, ownerId INTEGER, size TEXT, name TEXT, photoName TEXT, photoUri TEXT, geoX REAL, geoY REAL, geoZ REAL)")
            sql.execute("CREATE TABLE reviews(id INTEGER PRIMARY KEY, dogId INTEGER, score INTEGER)")
            sql.execute("CREATE INDEX review_dog ON reviews(dogId)")
            sql.execute("CREATE TABLE meetups(id INTEGER PRIMARY KEY, creatorDogId INTEGER, dateMillis INTEGER, geoX REAL, geoY REAL, geoZ REAL)")
            sql.execute("CREATE TABLE meetup_attendance(meetupId INTEGER, userId INTEGER, PRIMARY KEY(meetupId, userId))")
        }
        addDog(1, 0.0, ownerId = 1)
    }

    override fun tearDown() { db.close() }

    private fun addDog(id: Long, longitude: Double, ownerId: Long = 2, size: String = "MEDIANO") {
        db.prepareStatement("INSERT INTO dogs VALUES(?, ?, ?, 'Toby', 'dog_photo_2', NULL, ?, ?, ?)").use {
            it.setLong(1, id); it.setLong(2, ownerId); it.setString(3, size)
            it.setDouble(4, GeoPoint.x(0.0, longitude)); it.setDouble(5, GeoPoint.y(0.0, longitude)); it.setDouble(6, GeoPoint.z(0.0))
            it.executeUpdate()
        }
    }

    private fun query(request: SearchPage, dogs: Boolean = true): List<Map<String, Any?>> {
        val query = PageQuery.build(request, dogs, 1, "MEDIANO")
        db.prepareStatement(query.sql).use { stmt ->
            query.bindTo(object : SupportSQLiteProgram {
                override fun bindNull(index: Int) { stmt.setObject(index, null) }
                override fun bindLong(index: Int, value: Long) { stmt.setLong(index, value) }
                override fun bindDouble(index: Int, value: Double) { stmt.setDouble(index, value) }
                override fun bindString(index: Int, value: String) { stmt.setString(index, value) }
                override fun bindBlob(index: Int, value: ByteArray) { stmt.setBytes(index, value) }
                override fun clearBindings() { stmt.clearParameters() }
                override fun close() {}
            })
            stmt.executeQuery().use { result ->
                return buildList {
                    while (result.next()) add((1..result.metaData.columnCount).associate {
                        result.metaData.getColumnLabel(it) to result.getObject(it)
                    })
                }
            }
        }
    }

    private fun List<Map<String, Any?>>.ids() = map { (it.getValue("id") as Number).toLong() }

    fun testHalfMillionDogsReturnOnlyOnePageWithoutLocation() {
        db.createStatement().use {
            it.execute("""WITH RECURSIVE n(i) AS (SELECT 2 UNION ALL SELECT i+1 FROM n WHERE i <= 500000)
                INSERT INTO dogs SELECT i, 2, 'MEDIANO', 'Dog', 'dog_photo_2', NULL, 1.0, 0.0, 0.0 FROM n""")
        }
        val first = query(SearchPage(null, 10))
        val second = query(SearchPage(null, 10, page = 1))
        assertEquals(30, first.size)
        assertEquals(30, second.size)
        assertTrue(first.ids().intersect(second.ids().toSet()).isEmpty())
        assertFalse(first.ids().contains(1))
    }

    fun testNoNearbyDogsUsePagedFallback() {
        for (id in 2L..76L) addDog(id, 20.0)
        val center = UserLocation(0.0, 0.0)
        val pages = (0..2).map { query(SearchPage(center, 1, page = it)) }
        assertEquals(listOf(30, 30, 15), pages.map { it.size })
        assertEquals(75, pages.flatMap { it.ids() }.distinct().size)
        assertEquals(1, (pages[0][0]["outsideRadius"] as Number).toInt())
    }

    fun testRadiusExpansionUsesFullDatabaseAndExcludesOtherSizes() {
        addDog(2, 0.01); addDog(3, 0.05); addDog(4, 0.02, size = "GRANDE")
        val center = UserLocation(0.0, 0.0)
        assertEquals(listOf(2L), query(SearchPage(center, 2)).ids())
        assertEquals(listOf(2L, 3L), query(SearchPage(center, 10)).ids())
        assertEquals(0, (query(SearchPage(center, 10))[0]["outsideRadius"] as Number).toInt())
    }

    fun testMeetupsDefaultPopularityAndBothDistanceDirections() {
        db.createStatement().use {
            for (id in 1..3) {
                val lon = id * 0.01
                it.execute("INSERT INTO meetups VALUES($id, 1, $id, ${GeoPoint.x(0.0, lon)}, ${GeoPoint.y(0.0, lon)}, 0.0)")
            }
            it.execute("INSERT INTO meetup_attendance VALUES(1, 1), (2, 2), (2, 3), (3, 2)")
        }
        val base = SearchPage(UserLocation(0.0, 0.0), 10)
        assertEquals(listOf(2L, 1L, 3L), query(base, false).ids())
        assertEquals(listOf(1L, 2L, 3L), query(base.copy(order = MeetupOrder.NEAREST), false).ids())
        assertEquals(listOf(3L, 2L, 1L), query(base.copy(order = MeetupOrder.FARTHEST), false).ids())
        assertEquals(listOf(2L, 1L, 3L), query(base.copy(center = null, order = MeetupOrder.FARTHEST), false).ids())
        assertEquals(1, (query(base, false).first { (it["id"] as Number).toLong() == 1L }["isJoined"] as Number).toInt())
        db.createStatement().use { it.execute("INSERT INTO meetup_attendance VALUES(3, 4), (3, 5)") }
        assertEquals(3L, query(base, false).ids().first())
    }

    fun testMeetupsFallbackIsAlsoPaged() {
        db.createStatement().use {
            it.execute("""WITH RECURSIVE n(i) AS (SELECT 1 UNION ALL SELECT i+1 FROM n WHERE i < 65)
                INSERT INTO meetups SELECT i, 1, i, 1.0, 0.0, 0.0 FROM n""")
        }
        for (center in listOf(null, UserLocation(80.0, 0.0))) {
            val pages = (0..2).map { query(SearchPage(center, 1, page = it), false) }
            assertEquals(listOf(30, 30, 5), pages.map { it.size })
            assertEquals(65, pages.flatMap { it.ids() }.distinct().size)
        }
    }

    fun testGreatCircleFilterHandlesDateLineAndPoles() {
        addDog(2, -179.99)
        addDog(3, 179.99)
        assertEquals(setOf(2L, 3L), query(SearchPage(UserLocation(0.0, 180.0), 3)).ids().toSet())
        // Both longitudes are equally close to the North Pole; no rectangular longitude cutoff.
        assertEquals(setOf(2L, 3L), query(SearchPage(UserLocation(90.0, 0.0), 11000)).ids().toSet())
    }
}
