plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
  namespace = "com.ali.getit"
  compileSdk = 34
  defaultConfig {
    applicationId = "com.ali.getit"; minSdk = 24; targetSdk = 33
    versionCode = 2; versionName = "1.1"
    ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
  }
  signingConfigs { create("rel") {
    storeFile = file("../getit.jks"); storePassword = "getit123"; keyAlias = "getit"; keyPassword = "getit123" } }
  buildTypes { release { isMinifyEnabled = false; signingConfig = signingConfigs.getByName("rel") } }
  packaging { jniLibs { useLegacyPackaging = true } }
  compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
  kotlinOptions { jvmTarget = "17" }
}
dependencies {
  implementation("androidx.appcompat:appcompat:1.6.1")
  implementation("io.github.junkfood02.youtubedl-android:library:0.18.1")
  implementation("io.github.junkfood02.youtubedl-android:ffmpeg:0.18.1")
}
