package com.example.marathontracker

import android.app.Application
import com.mappls.sdk.maps.Mappls

class MarathonTrackerApp : Application() {
  override fun onCreate() {
    super.onCreate()
    Mappls.getInstance(this)
  }
}
