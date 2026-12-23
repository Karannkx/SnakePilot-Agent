plugins {
  id("com.android.application"); id("org.jetbrains.kotlin.android"); id("org.jetbrains.kotlin.plugin.compose")
}
android {
  namespace = "com.karan.snakeagent"; compileSdk = 35
  defaultConfig {
    applicationId = (findProperty("appId") as String?) ?: "com.karan.snakeagent"
    minSdk = 26; targetSdk = 35; versionCode = 1; versionName = "0.1.0"
  }
  signingConfigs {
    create("release") {
      System.getenv("KEYSTORE_FILE")?.let {
        storeFile = file(it); storePassword = System.getenv("KEYSTORE_PASSWORD")
        keyAlias = "snakepilot"; keyPassword = storePassword
      }
    }
  }
  buildTypes { release { signingConfig = signingConfigs.getByName("release") } }
  buildFeatures { compose = true }
  compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
  kotlinOptions { jvmTarget = "17" }
  lint { abortOnError = false }
}
dependencies {
  implementation(platform("androidx.compose:compose-bom:2024.12.01"))
  implementation("androidx.compose.material3:material3")
  implementation("androidx.activity:activity-compose:1.9.3")
  testImplementation("junit:junit:4.13.2")
}
