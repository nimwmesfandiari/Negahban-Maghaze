plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "ir.negahban.maqaze"
    compileSdk = 35
    defaultConfig {
        applicationId = "ir.negahban.maqaze"
        minSdk = 23
        targetSdk = 32
        versionCode = 1
        versionName = "1.0"
    }
}