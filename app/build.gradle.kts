plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.swamendu.incrm"
    compileSdk = 36
    buildToolsVersion = "34.0.0"

    defaultConfig {
        applicationId = "com.swamendu.incrm"
        minSdk = 24
        targetSdk = 36
        versionCode = 208
        versionName = "22.6"
        vectorDrawables.useSupportLibrary = true
    }

    // Release signing is picked up from an optional keystore in the project root.
    // Without it the project still builds (release APK is simply unsigned).
    signingConfigs {
        val ks = rootProject.file("incrm.keystore")
        if (ks.exists()) {
            create("release") {
                storeFile = ks
                storePassword = System.getenv("INCRM_STORE_PASSWORD") ?: "incrm2026"
                keyAlias = System.getenv("INCRM_KEY_ALIAS") ?: "incrm"
                keyPassword = System.getenv("INCRM_KEY_PASSWORD") ?: "incrm2026"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android.txt"), "proguard-rules.pro")
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
        debug {
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
        freeCompilerArgs = freeCompilerArgs + "-Xjvm-default=all"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all { it.systemProperty("robolectric.graphicsMode", "NATIVE") }
    }

    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
    packaging {
        resources.excludes += setOf("/META-INF/{AL2.0,LGPL2.1}")
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.13")
    // Compose UI tests run on the JVM under Robolectric - no emulator needed
    testImplementation(platform("androidx.compose:compose-bom:2024.10.01"))
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
}

// Development helper: materialise the resolved runtime classpath (AARs + jars)
// so the APK can be assembled without Gradle's dex step.
tasks.register<Copy>("copyDeps") {
    from(configurations.getByName("releaseRuntimeClasspath"))
    into(layout.buildDirectory.dir("deps"))
}
