import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

/**
 * La clave de Maps vive en local.properties, que está ignorado por git.
 * En un clone sin clave el placeholder queda vacío y la app muestra el
 * panel offline en vez de un mapa en blanco.
 */
fun googleMapsApiKey(): String {
    val properties = Properties()
    val localFile = rootProject.file("local.properties")
    if (localFile.exists()) {
        runCatching { localFile.inputStream().use { properties.load(it) } }
    }
    return properties.getProperty("google.maps.api.key").orEmpty()
}

android {
    namespace = "com.example.dam_t2ep"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.dam_t2ep"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"

        manifestPlaceholders["googleMapsApiKey"] = googleMapsApiKey()

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)

    // Room Database
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Location
    implementation(libs.play.services.location)
    implementation(libs.play.services.maps)
    implementation(libs.maps.compose)

    // CameraX preview + ML Kit barcode scanning (bundled model, works offline)
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    // VideoCapture for the custody recording of step 5: the fifteen-second bound has
    // to be enforced while recording, which the system camera app cannot promise.
    implementation(libs.androidx.camera.video)
    implementation(libs.mlkit.barcode.scanning)

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}