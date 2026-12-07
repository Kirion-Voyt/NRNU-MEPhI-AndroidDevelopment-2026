plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val firebaseProjectId = providers.gradleProperty("leechFirebaseProjectId").orElse("").get()
require(firebaseProjectId.isEmpty() || Regex("[a-z][a-z0-9-]{4,28}[a-z0-9]").matches(firebaseProjectId)) {
    "leechFirebaseProjectId must contain the Firebase project ID."
}
val shipmentLinkHost = firebaseProjectId.takeIf { it.isNotEmpty() }?.let { "$it.web.app" }.orEmpty()

android {
    namespace = "com.example.leech"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.leech"
        manifestPlaceholders["shipmentLinksHost"] = shipmentLinkHost.ifEmpty { "leech.invalid" }
        buildConfigField("String", "SHIPMENT_LINKS_HOST", "\"$shipmentLinkHost\"")
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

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
        buildConfig = true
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
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
