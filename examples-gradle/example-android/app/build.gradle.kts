import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    // apply the i18n4k plugin
    id("de.comahe.i18n4k") version "0.12.0-SNAPSHOT"
}

android {
    namespace = "examples.android"
    compileSdk {
        version = release(37) {
            // Compose BOM 2026.11.01 requires API 37.1 or later.
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "examples.android"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    //  no lint needed
    lint {
        checkOnly.clear()
        checkOnly.add("nothing")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }


    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            // atomicfu and kotlinx-coroutines both ship Kotlin metadata files.
            pickFirsts += "/META-INF/kotlin-project-structure-metadata.json"
            pickFirsts += "**/default/**"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_11)
    }
}

// configure i18n4k
i18n4k {
    sourceCodeLocales = listOf("en",  "en_US", "de")
}

dependencies {

    // add the i18n4k dependency
    implementation("de.comahe.i18n4k:i18n4k-core-android:0.12.0-SNAPSHOT")
    implementation("de.comahe.i18n4k:i18n4k-cldr-plural-rules:0.12.0-SNAPSHOT")

    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.1")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation(platform("androidx.compose:compose-bom:2026.11.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
    androidTestImplementation(platform("androidx.compose:compose-bom:2026.11.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}