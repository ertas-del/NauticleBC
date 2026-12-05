import groovy.json.JsonSlurper
import java.time.Duration

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

/**
 * Firebase settings come from app/google-services.json when it is present (it is not a secret: access is
 * controlled by the Firestore rules). Without it the app builds as before and the account screen says
 * accounts are not set up yet. The google-services Gradle plugin is not used, so nothing fails without the file.
 */
@Suppress("UNCHECKED_CAST")
fun firebaseConfig(): Map<String, String> {
    val f = file("google-services.json")
    if (!f.exists()) return emptyMap()
    val root = JsonSlurper().parse(f) as Map<String, Any?>
    val project = root["project_info"] as Map<String, Any?>
    val clients = root["client"] as List<Map<String, Any?>>
    val client = clients.firstOrNull {
        val info = it["client_info"] as Map<String, Any?>
        (info["android_client_info"] as Map<String, Any?>)["package_name"] == "ca.nauticlebc.app"
    } ?: return emptyMap()
    val info = client["client_info"] as Map<String, Any?>
    val apiKey = ((client["api_key"] as List<Map<String, Any?>>).first())["current_key"] as String
    val oauth = (client["oauth_client"] as? List<Map<String, Any?>>).orEmpty()
    val invite = ((client["services"] as? Map<String, Any?>)?.get("appinvite_service") as? Map<String, Any?>)
        ?.get("other_platform_oauth_client") as? List<Map<String, Any?>>
    val web = (oauth + invite.orEmpty()).firstOrNull { (it["client_type"] as Number).toInt() == 3 }?.get("client_id") as? String
    return mapOf(
        "FIREBASE_API_KEY" to apiKey,
        "FIREBASE_APP_ID" to (info["mobilesdk_app_id"] as String),
        "FIREBASE_PROJECT_ID" to (project["project_id"] as String),
        "FIREBASE_SENDER_ID" to (project["project_number"] as String),
        "FIREBASE_STORAGE_BUCKET" to ((project["storage_bucket"] as? String) ?: ""),
        "GOOGLE_WEB_CLIENT_ID" to (web ?: ""),
    )
}

/**
 * Google Play builds pass -PplayStore=true. Play handles updates there, so the GitHub update check is switched off,
 * and the bundle is signed with the private upload key that CI writes from repository secrets (never committed).
 */
val playStore = project.findProperty("playStore") == "true"
val uploadKeystore: String? = System.getenv("UPLOAD_KEYSTORE_PATH")?.takeIf { it.isNotBlank() }
if (playStore && uploadKeystore == null) throw GradleException("Play builds need UPLOAD_KEYSTORE_PATH and the upload key secrets")

android {
    namespace = "ca.nauticlebc.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "ca.nauticlebc.app"
        minSdk = 26
        targetSdk = 36
        // Alpha builds from CI pass -PbuildNumber (the workflow run number) so every release counts up and the
        // in-app update check can tell an older install from a newer one. Local and PR builds stay at 4.
        val buildNumber = (project.findProperty("buildNumber") as String?)?.toIntOrNull()
        // Play builds count from 10000 + their own workflow run number, so they never clash with alpha numbers.
        versionCode = when {
            buildNumber == null -> 4
            playStore -> 10000 + buildNumber
            else -> 100 + buildNumber
        }
        versionName = when {
            buildNumber == null -> "0.1.3"
            playStore -> "0.3.$buildNumber"
            else -> "0.2.$buildNumber"
        }
        buildConfigField("boolean", "PLAY_STORE", playStore.toString())
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        val fb = firebaseConfig()
        for (key in listOf("FIREBASE_API_KEY", "FIREBASE_APP_ID", "FIREBASE_PROJECT_ID", "FIREBASE_SENDER_ID", "FIREBASE_STORAGE_BUCKET", "GOOGLE_WEB_CLIENT_ID")) {
            buildConfigField("String", key, "\"" + (fb[key] ?: "") + "\"")
        }
    }

    signingConfigs {
        create("alpha") {
            storeFile = file("alpha.keystore")
            storePassword = "nauticlebc-alpha"
            keyAlias = "nauticlebc"
            keyPassword = "nauticlebc-alpha"
        }
        if (uploadKeystore != null) {
            create("upload") {
                storeFile = file(uploadKeystore)
                storePassword = System.getenv("UPLOAD_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("UPLOAD_KEY_ALIAS")?.takeIf { it.isNotBlank() } ?: "upload"
                keyPassword = System.getenv("UPLOAD_KEY_PASSWORD")?.takeIf { it.isNotBlank() } ?: System.getenv("UPLOAD_KEYSTORE_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("alpha")
        }
        release {
            isMinifyEnabled = false
            signingConfig = if (playStore) signingConfigs.getByName("upload") else signingConfigs.getByName("alpha")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    testOptions {
        // Lets Robolectric tests (the map screenshots) see the app's strings and assets.
        unitTests.isIncludeAndroidResources = true
    }

    lint {
        // Reports for the bug check in .github/workflows/map-shots.yml; lint does not fail any build.
        abortOnError = false
        textReport = true
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.kotlinx.serialization.json)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services)
    implementation(libs.googleid)
    implementation(libs.kotlinx.coroutines.play.services)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

// The app reads only the generated content bundle. Build it from /content before every build.
val buildContentBundle by tasks.registering(Exec::class) {
    group = "content"
    description = "Validate /content and write app/src/main/assets/content/bundle.json"
    workingDir = rootProject.projectDir
    commandLine("python3", "tools/build_bundle.py")
    inputs.dir(rootProject.file("content"))
    inputs.dir(rootProject.file("schemas"))
    inputs.dir(rootProject.file("tools"))
    outputs.file(layout.projectDirectory.file("src/main/assets/content/bundle.json"))
}

tasks.named("preBuild") {
    dependsOn(buildContentBundle)
}

// The screenshot tests start Robolectric, which downloads a large Android jar; normal test runs leave them out
// entirely so a slow or failed download cannot break the build.
if (System.getenv("MAP_SHOTS") != "1" && System.getenv("APP_SHOTS") != "1") {
    tasks.withType<Test>().configureEach { exclude("**/*ScreenshotTest*") }
}

// Map screenshots (MAP_SHOTS=1, .github/workflows/map-shots.yml): the workflow downloads Robolectric's Android jars
// with retries into ROBOLECTRIC_JARS, and Robolectric runs offline from there (its own downloader kept failing).
System.getenv("ROBOLECTRIC_JARS")?.takeIf { it.isNotBlank() }?.let { jars ->
    tasks.withType<Test>().configureEach {
        systemProperty("robolectric.offline", "true")
        systemProperty("robolectric.dependency.dir", jars)
        // Name each screenshot test as it runs, and stop a hung run so the pictures taken so far still publish.
        testLogging { events("started", "passed", "failed", "skipped") }
        timeout.set(Duration.ofMinutes(25))
    }
}
