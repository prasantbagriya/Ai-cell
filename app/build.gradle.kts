plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

dependencies {\n    implementation("androidx.core:core-ktx:1.15.0")\n}\n\nandroid {
    namespace = "com.example.aicallingroom"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.aicallingroom"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
