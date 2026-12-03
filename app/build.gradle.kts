import groovy.json.JsonSlurper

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

android {
    namespace = "ca.nauticlebc.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "ca.nauticlebc.app"
        minSdk = 26
        targetSdk = 35
        // Alpha builds from CI pass -PbuildNumber (the workflow run number) so every release counts up and the
        // in-app update check can tell an older install from a newer one. Local and PR builds stay at 4.
        val buildNumber = (project.findProperty("buildNumber") as String?)?.toIntOrNull()
        versionCode = if (buildNumber != null) 100 + buildNumber else 4
        versionName = if (buildNumber != null) "0.2.$buildNumber" else "0.1.3"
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
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("alpha")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("alpha")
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
