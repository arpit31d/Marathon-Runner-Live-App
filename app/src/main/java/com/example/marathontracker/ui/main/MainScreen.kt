package com.example.marathontracker.ui.main

import android.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.navigation3.runtime.NavKey
import com.example.marathontracker.data.DefaultDataRepository
import com.example.marathontracker.data.MarathonSimulator
import com.example.marathontracker.data.MarathonRoute
import com.example.marathontracker.data.Participant
import com.mappls.sdk.maps.MapView
import com.mappls.sdk.maps.MapplsMap
import com.mappls.sdk.maps.annotations.Marker
import com.mappls.sdk.maps.annotations.MarkerOptions
import com.mappls.sdk.maps.annotations.PolylineOptions
import com.mappls.sdk.maps.camera.CameraUpdateFactory
import com.mappls.sdk.maps.geometry.LatLng

@Composable
fun MainScreen(
  onItemClick: (NavKey) -> Unit,
  modifier: Modifier = Modifier,
  viewModel: MainScreenViewModel = viewModel {
    MainScreenViewModel(DefaultDataRepository(MarathonSimulator()))
  },
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  var selectedParticipantId by remember { mutableStateOf<String?>(null) }

  Surface(
    modifier = modifier.fillMaxSize(),
    color = MaterialTheme.colorScheme.background
  ) {
    when (state) {
      MainScreenUiState.Loading -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Text(text = "Initializing Live Tracker...", style = MaterialTheme.typography.titleMedium)
        }
      }
      is MainScreenUiState.Success -> {
        val participants = (state as MainScreenUiState.Success).data
        val selected = participants.firstOrNull { it.id == selectedParticipantId } ?: participants.firstOrNull()
        
        Column(modifier = Modifier.fillMaxSize()) {
          Box(
            modifier = Modifier
              .weight(1.2f)
              .fillMaxWidth()
          ) {
            MapplsMapContainer(
              participants = participants,
              selectedParticipant = selected,
              modifier = Modifier.fillMaxSize()
            )
          }

          Column(
            modifier = Modifier
              .weight(1.0f)
              .fillMaxWidth()
              .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
              .padding(top = 8.dp)
          ) {
            Text(
              text = "Live Leaderboard",
              style = MaterialTheme.typography.titleMedium,
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
              color = MaterialTheme.colorScheme.onSurface
            )

            LazyColumn(
              modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
            ) {
              items(participants, key = { it.id }) { participant ->
                val isSelected = participant.id == selectedParticipantId
                ParticipantItem(
                  participant = participant,
                  isSelected = isSelected,
                  onClick = { selectedParticipantId = participant.id }
                )
              }
            }
          }
        }
      }
      is MainScreenUiState.Error -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Text(text = "Error: ${(state as MainScreenUiState.Error).throwable.message}")
        }
      }
    }
  }
}

@Composable
fun MapplsMapContainer(
  participants: List<Participant>,
  selectedParticipant: Participant?,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  var activeMapplsMap by remember { mutableStateOf<MapplsMap?>(null) }
  val activeMarkers = remember { mutableMapOf<String, Marker>() }

  val mapView = remember {
    MapView(context).apply {
      onCreate(null)
    }
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_START -> mapView.onStart()
        Lifecycle.Event.ON_RESUME -> mapView.onResume()
        Lifecycle.Event.ON_PAUSE -> mapView.onPause()
        Lifecycle.Event.ON_STOP -> mapView.onStop()
        Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
        else -> {}
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
      mapView.onDestroy()
    }
  }

  LaunchedEffect(mapView) {
    mapView.getMapAsync(object : com.mappls.sdk.maps.OnMapReadyCallback {
      override fun onMapReady(map: MapplsMap) {
        activeMapplsMap = map
        map.addPolyline(
          PolylineOptions()
            .addAll(MarathonRoute.points)
            .color(Color.parseColor("#007AFF"))
            .width(6f)
        )
        map.animateCamera(CameraUpdateFactory.newLatLngZoom(MarathonRoute.points.first(), 13.5))
      }

      override fun onMapError(errorCode: Int, errorMessage: String?) {
      }
    })
  }

  LaunchedEffect(participants, activeMapplsMap) {
    val map = activeMapplsMap ?: return@LaunchedEffect
    participants.forEach { participant ->
      val marker = activeMarkers[participant.id]
      if (marker == null) {
        val newMarker = map.addMarker(
          MarkerOptions()
            .position(participant.currentLatLng)
            .title(participant.name)
            .snippet("Rank: #${participant.rank} | Speed: ${String.format("%.1f", participant.speedKmh)} km/h")
        )
        if (newMarker != null) {
          activeMarkers[participant.id] = newMarker
        }
      } else {
        marker.position = participant.currentLatLng
        marker.title = participant.name
        marker.snippet = "Rank: #${participant.rank} | Speed: ${String.format("%.1f", participant.speedKmh)} km/h"
      }
    }
  }

  LaunchedEffect(selectedParticipant, activeMapplsMap) {
    val map = activeMapplsMap ?: return@LaunchedEffect
    val p = selectedParticipant ?: return@LaunchedEffect
    map.animateCamera(CameraUpdateFactory.newLatLng(p.currentLatLng))
  }

  AndroidView(
    factory = { mapView },
    modifier = modifier
  )
}

@Composable
fun ParticipantItem(
  participant: Participant,
  isSelected: Boolean,
  onClick: () -> Unit
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 6.dp)
      .clickable { onClick() },
    colors = CardDefaults.cardColors(
      containerColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
      } else {
        MaterialTheme.colorScheme.surface
      }
    ),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    shape = RoundedCornerShape(12.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(Color.parseColor(participant.colorHex).let { androidx.compose.ui.graphics.Color(it) }),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = participant.rank.toString(),
            color = androidx.compose.ui.graphics.Color.White,
            style = MaterialTheme.typography.bodyMedium
          )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = participant.name,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
          )
          Text(
            text = "Speed: ${String.format("%.1f", participant.speedKmh)} km/h",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }

        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = "${String.format("%.2f", participant.distanceCoveredKm)} / ${String.format("%.2f", MarathonRoute.totalLengthKm)} km",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
          )
          Text(
            text = "ETA: ${formatTime(participant.estimatedFinishTimeSeconds)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        LinearProgressIndicator(
          progress = { participant.progressPercent },
          modifier = Modifier
            .weight(1f)
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp)),
          color = Color.parseColor(participant.colorHex).let { androidx.compose.ui.graphics.Color(it) },
          trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
          text = "${(participant.progressPercent * 100).toInt()}%",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }
  }
}

private fun formatTime(seconds: Long): String {
  val h = seconds / 3600
  val m = (seconds % 3600) / 60
  val s = seconds % 60
  return String.format("%02d:%02d:%02d", h, m, s)
}
