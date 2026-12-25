plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "fr.chatondearu.nmcc"
    compileSdk = 36

    defaultConfig {
        // Installed id (ADR-015 amendment); `namespace` and source packages keep the old name.
        applicationId = "net.neomatix.nmcc"
        minSdk = 29
        targetSdk = 36
        versionCode = 6
        versionName = "0.5.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Set by `pnpm android:release` (app signing key) and `pnpm android:bundle` (Play upload
    // key), ADR-015. Without it a release build stays unsigned.
    val releaseKeystore = System.getenv("NMCC_KEYSTORE_FILE")
    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = System.getenv("NMCC_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("NMCC_KEY_ALIAS")
                keyPassword = System.getenv("NMCC_KEY_PASSWORD")
            }
        }
    }

    // ADR-017: same id and app signing key; the SMS filter only exists in `github`.
    flavorDimensions += "store"
    productFlavors {
        create("github") {
            dimension = "store"
            isDefault = true
            buildConfigField("boolean", "SMS_FILTER", "true")
            buildConfigField("boolean", "HTTPS_ONLY", "false")
        }
        create("play") {
            dimension = "store"
            buildConfigField("boolean", "SMS_FILTER", "false")
            buildConfigField("boolean", "HTTPS_ONLY", "true")
        }
    }

    buildTypes {
        debug {
            // Installs next to the release app, which is signed with another key.
            applicationIdSuffix = ".debug"
        }
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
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

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                val root = rootDir.parentFile
                it.systemProperty("nmcc.root", root.absolutePath)
                // The parity tests read these files: without this an edit leaves the task up to date.
                it.inputs.files(
                    File(root, "design/tokens/md3-colors.json"),
                    File(root, "design/tokens/component-roles.json"),
                )
            }
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(project(":matcher"))

    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.navigation:navigation-compose:2.8.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
    // The activity the Compose test rule launches.
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    testImplementation(composeBom)
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
}

// Unit tests run on debug only: the test activity above is not in release.
androidComponents {
    beforeVariants(selector().withBuildType("release")) {
        (it as com.android.build.api.variant.HasUnitTestBuilder).enableUnitTest = false
    }
}
