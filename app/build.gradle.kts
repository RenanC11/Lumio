import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

// Chaves lidas do arquivo secrets.properties (fica só no seu computador)
val secrets = Properties().apply {
    val f = rootProject.file("secrets.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun secret(name: String): String = System.getenv(name)?.takeIf { it.isNotBlank() } ?: secrets.getProperty(name, "")

android {
    namespace = "com.lumio.tv"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.lumio.tv"
        minSdk = 26
        targetSdk = 34
        // No GitHub, a versão vem da Release (tag v0.2.0). No Android Studio, usa estes valores.
        versionCode = (System.getenv("VERSION_CODE") ?: "1").toInt()
        versionName = System.getenv("VERSION_NAME")?.removePrefix("v") ?: "0.1.0"

        // Chave do TMDB direto no código (repositório público: qualquer um pode vê-la; se for bloqueada, gere outra e troque aqui)
        buildConfigField("String", "TMDB_API_KEY", "\"${secret("TMDB_API_KEY").ifBlank { "94bde63fac45954dfd0df46987e7a981" }}\"")
        buildConfigField("String", "GITHUB_REPO", "\"${secret("GITHUB_REPO").ifBlank { "RenanC11/Lumio" }}\"")
    }

    // Uso pessoal: uma chave fixa guardada no próprio projeto. Assim o APK do GitHub e o do
    // Android Studio têm a mesma assinatura, e as atualizações instalam por cima.
    signingConfigs {
        create("lumio") {
            storeFile = file("lumio.keystore")
            storePassword = "lumio123"
            keyAlias = "lumio"
            keyPassword = "lumio123"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("lumio")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("lumio")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.tv:tv-material:1.0.0")

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-kotlinx-serialization:2.11.0")
    implementation("io.coil-kt:coil-compose:2.7.0")
}
