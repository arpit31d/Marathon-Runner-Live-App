package com.example.marathontracker.data

import com.mappls.sdk.maps.geometry.LatLng
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Participant(
  val id: String,
  val name: String,
  val currentLatLng: LatLng,
  val speedKmh: Double,
  val elapsedTimeSeconds: Long,
  val distanceCoveredKm: Double,
  val estimatedFinishTimeSeconds: Long,
  val progressPercent: Float,
  val rank: Int,
  val colorHex: String,
  val history: List<LatLng>
)

object MarathonRoute {
  val points = listOf(
    LatLng(28.6129, 77.2295),
    LatLng(28.6150, 77.2260),
    LatLng(28.6180, 77.2220),
    LatLng(28.6210, 77.2180),
    LatLng(28.6240, 77.2150),
    LatLng(28.6280, 77.2150),
    LatLng(28.6310, 77.2180),
    LatLng(28.6330, 77.2220),
    LatLng(28.6310, 77.2260),
    LatLng(28.6280, 77.2295),
    LatLng(28.6240, 77.2330),
    LatLng(28.6210, 77.2360),
    LatLng(28.6180, 77.2380),
    LatLng(28.6150, 77.2360),
    LatLng(28.6129, 77.2295)
  )

  val totalLengthKm = calculateRouteLength(points)

  private fun calculateRouteLength(route: List<LatLng>): Double {
    var length = 0.0
    for (i in 0 until route.size - 1) {
      length += distance(route[i], route[i+1])
    }
    return length
  }

  fun distance(p1: LatLng, p2: LatLng): Double {
    val earthRadius = 6371.0
    val lat1 = Math.toRadians(p1.latitude)
    val lon1 = Math.toRadians(p1.longitude)
    val lat2 = Math.toRadians(p2.latitude)
    val lon2 = Math.toRadians(p2.longitude)
    val dLat = lat2 - lat1
    val dLon = lon2 - lon1
    val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(lat1) * cos(lat2) *
            sin(dLon / 2) * sin(dLon / 2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return earthRadius * c
  }

  fun getLatLngAtProgress(progress: Float): LatLng {
    if (points.isEmpty()) return LatLng(0.0, 0.0)
    if (progress <= 0f) return points.first()
    if (progress >= 1f) return points.last()

    val targetDist = progress * totalLengthKm
    var currentDist = 0.0
    for (i in 0 until points.size - 1) {
      val segmentDist = distance(points[i], points[i+1])
      if (currentDist + segmentDist >= targetDist) {
        val segmentProgress = (targetDist - currentDist) / segmentDist
        val lat = points[i].latitude + (points[i+1].latitude - points[i].latitude) * segmentProgress
        val lng = points[i].longitude + (points[i+1].longitude - points[i].longitude) * segmentProgress
        return LatLng(lat, lng)
      }
      currentDist += segmentDist
    }
    return points.last()
  }
}

class MarathonSimulator {
  private val baseSpeeds = mapOf(
    "1" to Pair("Aarav", 15.5),
    "2" to Pair("Priya", 14.8),
    "3" to Pair("Vikram", 14.0),
    "4" to Pair("Kabir", 13.5),
    "5" to Pair("Neha", 12.8)
  )

  private val colors = mapOf(
    "1" to "#FF3B30",
    "2" to "#34C759",
    "3" to "#007AFF",
    "4" to "#FF9500",
    "5" to "#AF52DE"
  )

  private val progressList = mutableMapOf<String, Float>()
  private val histories = mutableMapOf<String, MutableList<LatLng>>()

  fun startTracking(): Flow<List<Participant>> = flow {
    var elapsedSeconds = 0L
    baseSpeeds.keys.forEach { id ->
      progressList[id] = 0.0f
      histories[id] = mutableListOf(MarathonRoute.points.first())
    }

    while (true) {
      elapsedSeconds += 10L
      val participants = baseSpeeds.map { (id, info) ->
        val name = info.first
        val baseSpeed = info.second
        val variance = (Math.random() - 0.5) * 1.5
        val speed = (baseSpeed + variance).coerceAtLeast(8.0)
        
        val prevProgress = progressList[id] ?: 0f
        val distanceIncrement = (speed / 3600.0) * 10L
        val currentDistance = (prevProgress * MarathonRoute.totalLengthKm) + distanceIncrement
        val progress = (currentDistance / MarathonRoute.totalLengthKm).toFloat().coerceIn(0.0f, 1.0f)
        progressList[id] = progress

        val currentLatLng = MarathonRoute.getLatLngAtProgress(progress)
        val historyList = histories[id] ?: mutableListOf()
        if (historyList.isEmpty() || MarathonRoute.distance(historyList.last(), currentLatLng) > 0.05) {
          historyList.add(currentLatLng)
        }

        val remainingDistance = (1.0 - progress) * MarathonRoute.totalLengthKm
        val remainingTimeSeconds = if (speed > 0) (remainingDistance / speed * 3600.0).toLong() else 0L
        val estimatedFinish = elapsedSeconds + remainingTimeSeconds

        Participant(
          id = id,
          name = name,
          currentLatLng = currentLatLng,
          speedKmh = speed,
          elapsedTimeSeconds = elapsedSeconds,
          distanceCoveredKm = currentDistance,
          estimatedFinishTimeSeconds = estimatedFinish,
          progressPercent = progress,
          rank = 1,
          colorHex = colors[id] ?: "#000000",
          history = historyList.toList()
        )
      }

      val sorted = participants.sortedByDescending { it.distanceCoveredKm }
      val ranked = sorted.mapIndexed { index, participant ->
        participant.copy(rank = index + 1)
      }

      emit(ranked)
      delay(1000)
    }
  }
}
