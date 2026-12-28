import java.util.Properties

plugins {
    id("com.android.application")
}

val signingProps = Properties()
val signingFile = rootProject.file("signing.properties")
val hasReleaseSigning = signingFile.exists()
if (hasReleaseSigning) {
    signingFile.inputStream().use { signingProps.load(it) }
}

android {
    namespace = "com.dirtyvivo"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.dirtyvivo"
        minSdk = 28
        targetSdk = 36
        versionCode = 17
        versionName = "1.3.1"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = rootProject.file(signingProps.getProperty("storeFile"))
                storePassword = signingProps.getProperty("storePassword")
                keyAlias = signingProps.getProperty("keyAlias")
                keyPassword = signingProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
}

dependencies {
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
    testImplementation("junit:junit:4.13.2")
}
