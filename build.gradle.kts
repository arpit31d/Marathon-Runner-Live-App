buildscript {
  repositories {
    google()
    mavenCentral()
    maven(url = "https://maven.mappls.com/repository/mappls/")
  }
  dependencies {
    classpath("com.mappls.services:mappls-services:1.0.1")
  }
}

plugins {
  alias(libs.plugins.android.application) apply false
  alias(libs.plugins.compose.compiler) apply false
  alias(libs.plugins.kotlin.serialization) apply false
}