package com.example.marathontracker.data

import kotlinx.coroutines.flow.Flow

interface DataRepository {
  val participants: Flow<List<Participant>>
}

class DefaultDataRepository(private val simulator: MarathonSimulator) : DataRepository {
  override val participants: Flow<List<Participant>> = simulator.startTracking()
}
