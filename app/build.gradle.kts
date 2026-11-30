import java.io.File

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val mapboxEnvFile = rootProject.file(".env")
val mapboxGeneratedResDir = layout.buildDirectory.get().asFile.resolve("generated/res/mapbox")
val mapboxTokenResFile = File(mapboxGeneratedResDir, "values/mapbox_access_token.xml")

val generateMapboxTokenRes = tasks.register("generateMapboxTokenRes") {
    inputs.file(mapboxEnvFile).withPropertyName("mapboxEnvFile").optional()
    outputs.file(mapboxTokenResFile).withPropertyName("mapboxTokenResFile")

    doLast {
        val envFile = inputs.files.firstOrNull()?.takeIf { it.exists() }
        val envValues = if (envFile != null) {
            envFile.readLines().mapNotNull { raw ->
                val line = raw.trim()
                if (line.isEmpty() || line.startsWith("#")) return@mapNotNull null
                val withoutExport = line.removePrefix("export ").trim()
                val separator = withoutExport.indexOf('=')
                if (separator <= 0) return@mapNotNull null
                val key = withoutExport.substring(0, separator).trim()
                var value = withoutExport.substring(separator + 1).trim()
                if ((value.startsWith("\"") && value.endsWith("\"")) ||
                    (value.startsWith("'") && value.endsWith("'"))
                ) {
                    value = value.substring(1, value.length - 1)
                }
                key to value
            }.toMap()
        } else {
            emptyMap()
        }

        val token = envValues["MAPBOX_ACCESS_TOKEN"]
            ?: System.getenv("MAPBOX_ACCESS_TOKEN")
            ?: ""
        val configured = token.startsWith("pk.") && !token.contains("YOUR_")
        val safeToken = if (configured) {
            token.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("'", "\\'")
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
        } else {
            "YOUR_MAPBOX_ACCESS_TOKEN"
        }

        if (!configured) {
            logger.lifecycle(
                "Mapbox token not configured. Add MAPBOX_ACCESS_TOKEN=pk... to .env or the environment."
            )
        }

        val outputFile = outputs.files.singleFile
        outputFile.parentFile.mkdirs()
        outputFile.writeText(
            """
            <?xml version="1.0" encoding="utf-8"?>
            <resources xmlns:tools="http://schemas.android.com/tools">
                <string name="mapbox_access_token" translatable="false" tools:ignore="UnusedResources">$safeToken</string>
                <bool name="mapbox_token_configured">$configured</bool>
            </resources>
            """.trimIndent()
        )
    }
}

android {
    namespace = "com.example.shimoradar"

    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.shimoradar"
        minSdk = 26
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
    }

    androidResources {
        noCompress += "tflite"
    }

    packaging {
        resources {
            pickFirsts += "**/libtensorflowlite_jni.so"
            pickFirsts += "**/libtensorflowlite_flex.so"
        }

        jniLibs {
            pickFirsts += "**/libtensorflowlite_jni.so"
            pickFirsts += "**/libtensorflowlite_flex.so"
        }
    }

    sourceSets {
        getByName("main") {
            res.srcDir(mapboxGeneratedResDir)
        }
    }
}

tasks.named("preBuild") {
    dependsOn(generateMapboxTokenRes)
}

dependencies {
    // Splash screen
    implementation(libs.androidx.core.splashscreen)

    // AI inference (LiteRT, 16 KB page compatible)
    implementation(libs.litert)

    // Maps
    implementation(libs.mapbox.maps.android)

    // Jetpack Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)

    // Android Core and Lifecycle
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.navigation.compose)

    // CameraX
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)

    // Location services
    implementation(libs.play.services.location)

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)

    // Debugging
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}