import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

val secrets = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

// versionCode = cantidad de commits: siempre sube, y CI publica el release `android-<versionCode>`
// (ver .github/workflows/android-release.yml). Las apps instaladas comparan contra ese número.
val commitCount = providers.exec {
    commandLine("git", "rev-list", "--count", "HEAD")
    isIgnoreExitValue = true
}.standardOutput.asText.get().trim().toIntOrNull() ?: 1

android {
    namespace = "com.vampirefamiliar.master"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.vampirefamiliar.master"
        minSdk = 26
        targetSdk = 36
        versionCode = commitCount
        versionName = "0.$commitCount"
        val mapsKey = secrets.getProperty("MAPS_API_KEY", "").ifBlank { System.getenv("MAPS_API_KEY").orEmpty() }
        manifestPlaceholders["MAPS_API_KEY"] = mapsKey
    }
    signingConfigs {
        create("release") {
            // CI firma con la clave de los secrets; local, con la de debug.
            val keystore = System.getenv("RELEASE_KEYSTORE")?.let(::file)
            if (keystore != null && keystore.exists()) {
                storeFile = keystore
                storePassword = System.getenv("RELEASE_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("RELEASE_KEY_ALIAS")
                keyPassword = System.getenv("RELEASE_KEY_PASSWORD")
            } else {
                initWith(getByName("debug"))
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    implementation(project(":core"))
    implementation(libs.maps.compose)
    implementation(libs.play.services.maps)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
