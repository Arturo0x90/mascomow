package com.mascomow.data.repository

import androidx.sqlite.db.SimpleSQLiteQuery
import com.mascomow.data.local.entity.GeoPoint
import com.mascomow.device.UserLocation
import kotlin.math.cos

const val PAGE_SIZE = 30

enum class MeetupOrder(val label: String) {
    RECOMMENDED("Recomendadas"), NEAREST("Distancia: menor a mayor"), FARTHEST("Distancia: mayor a menor")
}

data class SearchPage(val center: UserLocation?, val radiusKm: Int, val page: Int = 0,
    val order: MeetupOrder = MeetupOrder.RECOMMENDED)

/** Filtering, fallback and LIMIT/OFFSET all run in SQLite. No full list reaches the UI. */
object PageQuery {
    fun build(request: SearchPage, dogs: Boolean, userId: Long, size: String = "") : SimpleSQLiteQuery {
        val center = request.center
        val args = mutableListOf<Any?>()
        val dot = if (center == null) "0.0" else {
            args.add(GeoPoint.x(center.latitude, center.longitude))
            args.add(GeoPoint.y(center.latitude, center.longitude))
            args.add(GeoPoint.z(center.latitude))
            "(geoX * ? + geoY * ? + geoZ * ?)"
        }
        val source = if (dogs) "dogs WHERE size = ? AND ownerId != ?" else "meetups"
        if (dogs) { args.add(size); args.add(userId) }
        args.add(if (center == null) -2.0 else cos(request.radiusKm / 6371.0088))
        val selection = if (dogs) """c.*, AVG(r.score) AS averageScore, COUNT(r.id) AS reviewCount"""
            else """c.*, d.name AS creatorDogName, d.photoName AS creatorPhotoName, d.photoUri AS creatorPhotoUri,
                (SELECT COUNT(*) FROM meetup_attendance a WHERE a.meetupId = c.id) AS participantCount,
                EXISTS(SELECT 1 FROM meetup_attendance a WHERE a.meetupId = c.id AND a.userId = ?) AS isJoined"""
        if (!dogs) args.add(userId)
        val join = if (dogs) "LEFT JOIN reviews r ON r.dogId = c.id" else "JOIN dogs d ON d.id = c.creatorDogId"
        val order = when {
            dogs -> if (center == null) "COALESCE(averageScore, 0) DESC, c.id" else "c.proximity DESC, c.id"
            request.order == MeetupOrder.NEAREST && center != null -> "c.proximity DESC, c.id"
            request.order == MeetupOrder.FARTHEST && center != null -> "c.proximity ASC, c.id"
            else -> "participantCount DESC, c.dateMillis, c.id"
        }
        args.add(PAGE_SIZE); args.add(request.page.coerceAtLeast(0) * PAGE_SIZE)
        return SimpleSQLiteQuery("""WITH candidates AS (SELECT *, $dot AS proximity FROM $source),
            nearby AS (SELECT id FROM candidates WHERE proximity >= ?)
            SELECT $selection, (NOT EXISTS(SELECT 1 FROM nearby)) AS outsideRadius
            FROM candidates c $join
            WHERE c.id IN (SELECT id FROM nearby) OR NOT EXISTS(SELECT 1 FROM nearby)
            ${if (dogs) "GROUP BY c.id" else ""}
            ORDER BY $order LIMIT ? OFFSET ?""", args.toTypedArray())
    }
}
