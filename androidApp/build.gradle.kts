import com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension
import java.util.Base64
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
    alias(libs.plugins.paparazzi)
}

// Firebase: one Android app, io.github.shyakdas.bageecha, for debug and release builds alike.
// google-services.json stays out of the public repo (it is in .gitignore). Put yours at
// androidApp/google-services.json; CI writes it from the FIREBASE_CONFIG secret (base64). Without
// either (forks, fresh clones, pull requests) a placeholder is written so the build, lint and tests
// still run. A placeholder build sends nothing anywhere: its key only has the right shape, the
// manifest switches Analytics, Performance, Crashlytics and messaging off for it, and
// BuildConfig.FIREBASE_CONFIGURED gives the app no-op trackers and default Remote Config values.
val bageechaApplicationId = "io.github.shyakdas.bageecha"
val firebasePlaceholderProjectId = "bageecha-placeholder"
val firebaseConfigFile: File = file("google-services.json")

fun placeholderFirebaseConfig(packageName: String): String =
    """
    {
      "project_info": {
        "project_number": "000000000000",
        "project_id": "$firebasePlaceholderProjectId",
        "storage_bucket": "$firebasePlaceholderProjectId.firebasestorage.app"
      },
      "client": [
        {
          "client_info": {
            "mobilesdk_app_id": "1:000000000000:android:0000000000000000",
            "android_client_info": { "package_name": "$packageName" }
          },
          "oauth_client": [],
          "api_key": [{ "current_key": "APlaceholderKeyForLocalBuildsOnly000000" }],
          "services": { "appinvite_service": { "other_platform_oauth_client": [] } }
        }
      ],
      "configuration_version": "1"
    }
    """.trimIndent()

if (!firebaseConfigFile.exists()) {
    val fromCi = System.getenv("FIREBASE_CONFIG")?.trim().orEmpty()
    if (fromCi.isNotEmpty()) {
        firebaseConfigFile.writeBytes(Base64.getMimeDecoder().decode(fromCi))
    } else {
        firebaseConfigFile.writeText(placeholderFirebaseConfig(bageechaApplicationId))
    }
}

val isRealFirebaseConfig: Boolean = !firebaseConfigFile.readText().contains(firebasePlaceholderProjectId)

// App Check debug secret for debug builds, so a reinstall keeps the same token and the AI keeps
// working. Make one in the Firebase console (App Check, Apps, Manage debug tokens, Generate token),
// then put it in local.properties as appCheckDebugSecret=... or in the APP_CHECK_DEBUG_SECRET
// environment variable (the App Distribution job reads it from a repository secret). Never commit it,
// and never put it in a build that anyone can download. Empty: the debug provider makes a new token
// on each fresh install, as before.
fun readAppCheckDebugSecret(): String {
    val localProperties = rootProject.file("local.properties")
    val fromFile =
        if (localProperties.exists()) {
            Properties().apply { localProperties.inputStream().use(::load) }.getProperty("appCheckDebugSecret")
        } else {
            null
        }
    val secret = (fromFile ?: System.getenv("APP_CHECK_DEBUG_SECRET")).orEmpty().trim()
    require(secret.all { it.isLetterOrDigit() || it == '-' }) {
        "appCheckDebugSecret should be the token from the Firebase console: letters, digits and dashes only."
    }
    return secret
}

val appCheckDebugSecret: String = readAppCheckDebugSecret()

val e2eTesting: Boolean = providers.gradleProperty("e2eTesting").orNull == "true"

android {
    namespace = "com.bageecha"
    // Compose Multiplatform 1.13 pulls AndroidX Compose 1.13, which needs Android API 37.1 to compile.
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = bageechaApplicationId
        minSdk = 26
        targetSdk = 36
        // CI passes -PversionCode / -PversionName for store uploads; local builds stay 1 / 0.1.0.
        versionCode = providers.gradleProperty("versionCode").orNull?.toInt() ?: 1
        versionName = providers.gradleProperty("versionName").orNull ?: "0.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Off only in builds with the placeholder Firebase config (fresh clones, forks, CI emulator).
        manifestPlaceholders +=
            mapOf(
                "firebaseAnalyticsDeactivated" to !isRealFirebaseConfig,
                "firebasePerformanceDeactivated" to !isRealFirebaseConfig,
                "firebaseCrashlyticsEnabled" to isRealFirebaseConfig,
                "firebaseMessagingAutoInitEnabled" to isRealFirebaseConfig,
            )
        buildConfigField("boolean", "FIREBASE_CONFIGURED", isRealFirebaseConfig.toString())
        // -Pe2eTesting=true: a debug or regression build the Maestro jobs can sign in to with a
        // Firebase test phone number. The release build type always sets it to false.
        buildConfigField("boolean", "E2E_TESTING", e2eTesting.toString())
    }

    signingConfigs {
        create("release") {
            // Signing secrets only ever come from CI environment variables, never from the repo.
            val keystorePath = System.getenv("KEYSTORE_PATH")
            if (keystorePath != null) {
                storeFile = file(keystorePath)
                storePassword = System.getenv("RELEASE_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("RELEASE_KEY_ALIAS")
                keyPassword = System.getenv("RELEASE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            // Same app id as release, so both report to the one Firebase app. A debug install
            // replaces a release install on the phone. src/debug/res renames it "Bageecha Dev".
            versionNameSuffix = "-debug"
            buildConfigField("String", "APP_CHECK_DEBUG_SECRET", "\"$appCheckDebugSecret\"")
        }
        release {
            // Upload the R8 mapping so release crashes are readable; skipped for placeholder config.
            configure<CrashlyticsExtension> {
                mappingFileUploadEnabled = isRealFirebaseConfig
            }
            isMinifyEnabled = true
            isShrinkResources = true
            if (System.getenv("KEYSTORE_PATH") != null) {
                signingConfig = signingConfigs.getByName("release")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            // A store build never skips Firebase's phone check, whatever -Pe2eTesting says.
            buildConfigField("boolean", "E2E_TESTING", "false")
        }
        // The Regression workflow's build: the release build type copied whole (R8 minify and resource
        // shrinking with the same rules, the release code in src/release, not debuggable), signed with
        // the debug key so an emulator can install it without the upload key. It is never uploaded.
        // 1.0.0 crashed at start only after R8, which a debug build can't show.
        create("regression") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
            versionNameSuffix = "-regression"
            buildConfigField("boolean", "E2E_TESTING", e2eTesting.toString())
            configure<CrashlyticsExtension> {
                mappingFileUploadEnabled = false
            }
            // Test runs stay out of the real app's crash reports, usage numbers and push topics. The
            // Firebase SDKs still start, so R8 problems in them still show.
            manifestPlaceholders +=
                mapOf(
                    "firebaseAnalyticsDeactivated" to true,
                    "firebasePerformanceDeactivated" to true,
                    "firebaseCrashlyticsEnabled" to false,
                    "firebaseMessagingAutoInitEnabled" to false,
                )
        }
    }
    // The regression build runs the release build's own code (App Check with Play Integrity).
    sourceSets.maybeCreate("regression").kotlin.srcDir("src/release/java")
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    lint {
        abortOnError = true
        warningsAsErrors = true
        disable +=
            setOf(
                "AndroidGradlePluginVersion",
                "GradleDependency",
                "NewerVersionAvailable",
                "OldTargetApi",
            )
    }
}

// Paparazzi renders without an Android context, so Compose resources are read from the test
// classpath. Put the shared module's generated resource assets there.
val sharedComposeAssets =
    project(":shared").layout.buildDirectory
        .dir("generated/assets/copyAndroidMainComposeResourcesToAndroidAssets")
        .get()
        .asFile
android.sourceSets.getByName("test").resources.srcDir(sharedComposeAssets)
tasks.matching { it.name == "processDebugUnitTestJavaRes" }.configureEach {
    dependsOn(":shared:copyAndroidMainComposeResourcesToAndroidAssets")
}

ktlint {
    version.set("1.8.0")
}

detekt {
    buildUponDefaultConfig = true
    allRules = false
    config.setFrom(files("$rootDir/config/detekt/detekt.yml"))
}

dependencies {
    // Screens, ViewModels, the data layer and Compose all come from :shared (Compose Multiplatform).
    implementation(project(":shared"))
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.config)
    implementation(libs.firebase.perf)
    implementation(libs.firebase.messaging)
    // In-app updates (the "new version" banner) and in-app review from Google Play.
    implementation(libs.play.app.update)
    implementation(libs.play.review)
    // App Check proves AI requests come from this app: Play Integrity for release, the debug
    // provider (a token registered in the Firebase console) for debug builds.
    implementation(libs.firebase.appcheck.playintegrity)
    debugImplementation(libs.firebase.appcheck.debug)
    // Only for E2eSetup: lets the Maestro jobs sign in with a test phone number. :shared already puts
    // firebase-auth in every build; this only lets the app module call it.
    implementation(libs.firebase.auth)
    testImplementation(libs.junit)
    testImplementation(kotlin("test"))
    testImplementation(libs.paparazzi)
    testImplementation(libs.koin.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(platform(libs.androidx.compose.bom))
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
