// GitHub runners often get HTTP 429 from Maven Central, so try Google's mirror of it first.
pluginManagement {
  repositories { google(); maven("https://maven-central.storage-download.googleapis.com/maven2/"); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
  repositories { google(); maven("https://maven-central.storage-download.googleapis.com/maven2/"); mavenCentral() }
}
rootProject.name = "SnakePilot-Agent"
include(":app")
