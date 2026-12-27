plugins {
    id("com.android.application")
}

android {
    namespace = "com.dirtyvivo"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.dirtyvivo"
        minSdk = 28
        targetSdk = 36
        versionCode = 13
        versionName = "1.6.6"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
}

dependencies {
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
}
