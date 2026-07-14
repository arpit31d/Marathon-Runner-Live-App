# Real-time Marathon Tracker

A premium native Android application engineered for real-time marathon tracking and participant analytics. Built using Jetpack Compose and the Mappls (MapmyIndia) Map SDK, it provides live route visualization and performance metrics for multiple competitors concurrently.
<img width="1080" height="2424" alt="image" src="https://github.com/user-attachments/assets/43c5c556-007e-4c44-a1c1-011fe2dbd6aa" />


## Features

- **Live Route & GPS Visualization**: Renders the complete marathon path as a high-contrast polyline on MapmyIndia maps. Real-time updates track and render each competitor's coordinates dynamically using custom markers.
- **Competitor Tracking**: Seamlessly monitors multiple participants concurrently. Focus camera controls allow users to lock the map view onto specific runners by selecting them from the leaderboard.
- **Real-Time Performance Dashboard**: A scrollable leaderboard display updates runner analytics dynamically, presenting:
  - Current rank and progress indicator
  - Speed (km/h)
  - Distance covered vs. total marathon distance
  - Real-time Estimated Time of Arrival (ETA)
- **Fluid Layout**: Clean split-screen UI optimized for live event monitoring.

## Tech Stack

- **UI Framework**: Jetpack Compose
- **Language**: Kotlin
- **Asynchronous Flow**: Kotlin Coroutines & Flow (StateFlow)
- **Map & Location Engine**: Mappls (MapmyIndia) Maps SDK for Android
- **Architecture Pattern**: MVVM (Model-View-ViewModel)
- **Build System**: Gradle Kotlin DSL

## Installation and Setup

### 1. Prerequisite Configuration Files
To initialize and authenticate the Mappls SDK, you must place your specific credentials in the app module directory:
1. Log in to the Mappls Developer Console.
2. Register the application package name: `com.example.marathontracker`
3. Input your SHA-256 signing certificate.
4. Download the generated signature files:
   - `<appId>.a.conf`
   - `<appId>.a.olf`
5. Place both files directly into the `/app` folder of the project.

### 2. Gradle Repositories
The SDK is resolved through the Mappls Maven repository, which is pre-configured in `settings.gradle.kts`:
```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven(url = "https://maven.mappls.com/repository/mappls/")
    }
}
```

### 3. Build & Run
Compile the application and deploy it on an active emulator or physical device.

Build Debug APK:
```bash
./gradlew assembleDebug --no-configuration-cache
```

Install and Launch:
```bash
./gradlew installDebug --no-configuration-cache
```
