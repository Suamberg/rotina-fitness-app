import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

fun readConfig(key: String, defaultValue: String = ""): String {
    val fromLocal = localProperties.getProperty(key)?.trim().orEmpty()
    val fromEnv = System.getenv(key)?.trim().orEmpty()
    val resolved = when {
        fromLocal.isNotEmpty() -> fromLocal
        fromEnv.isNotEmpty() -> fromEnv
        else -> defaultValue
    }
    return resolved
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
}

val signingKeystorePath = readConfig("ANDROID_KEYSTORE_PATH")
val signingKeystorePassword = readConfig("ANDROID_KEYSTORE_PASSWORD")
val signingKeyAlias = readConfig("ANDROID_KEY_ALIAS")
val signingKeyPassword = readConfig("ANDROID_KEY_PASSWORD")
val hasConsistentSigning = signingKeystorePath.isNotEmpty() &&
    file(signingKeystorePath).exists() &&
    signingKeystorePassword.isNotEmpty() &&
    signingKeyAlias.isNotEmpty() &&
    signingKeyPassword.isNotEmpty()

android {
    namespace = "com.rotinafitness.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.rotinafitness.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 5
        versionName = "1.4.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField(
            "String",
            "SUPABASE_URL",
            "\"${readConfig("SUPABASE_URL", "https://hqysrfrzughzxrnpvfms.supabase.co")}\""
        )
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"${readConfig("SUPABASE_ANON_KEY")}\"")
        buildConfigField(
            "String",
            "GITHUB_REPO",
            "\"${readConfig("GITHUB_REPO", "Suamberg/rotina-fitness-app")}\""
        )
    }

    signingConfigs {
        if (hasConsistentSigning) {
            create("consistentRelease") {
                storeFile = file(signingKeystorePath)
                storePassword = signingKeystorePassword
                keyAlias = signingKeyAlias
                keyPassword = signingKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            if (hasConsistentSigning) {
                signingConfig = signingConfigs.getByName("consistentRelease")
            }
        }
        release {
            isMinifyEnabled = false
            signingConfig = if (hasConsistentSigning) {
                signingConfigs.getByName("consistentRelease")
            } else {
                signingConfigs.getByName("debug")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)

    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
