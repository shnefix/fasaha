import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.sqldelight)
    alias(libs.plugins.ktlint)
}

// Without an Android SDK we build desktop only, so the project still runs with just a JDK.
val androidSdkPresent: Boolean =
    run {
        val fromEnv = System.getenv("ANDROID_HOME") ?: System.getenv("ANDROID_SDK_ROOT")
        val localProps = rootProject.file("local.properties")
        val fromProps =
            if (localProps.exists()) {
                localProps.readLines().firstOrNull { it.startsWith("sdk.dir=") }?.substringAfter("=")
            } else {
                null
            }
        (fromEnv ?: fromProps)?.let { file(it).isDirectory } ?: false
    }

if (androidSdkPresent) {
    apply(
        plugin =
            libs.plugins.androidApplication
                .get()
                .pluginId,
    )
}

kotlin {
    jvmToolchain(21)

    applyDefaultHierarchyTemplate {
        common {
            group("jvmShared") {
                withJvm()
                withAndroidTarget()
            }
        }
    }

    jvm("desktop")

    if (androidSdkPresent) {
        androidTarget {
            compilerOptions { jvmTarget.set(JvmTarget.JVM_21) }
        }
    }

    sourceSets {
        val desktopMain by getting
        // Code shared by desktop and Android (both JVM): the Claude API client.
        val jvmSharedMain by getting {
            dependencies { implementation(libs.anthropic.java) }
        }

        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.materialIconsExtended)
            implementation(compose.ui)
            implementation(compose.components.resources)

            implementation(libs.androidx.lifecycle.viewmodel.compose)
            implementation(libs.androidx.lifecycle.runtime.compose)

            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.datetime)

            implementation(libs.sqldelight.runtime)
            implementation(libs.sqldelight.coroutines)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
        desktopMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.kotlinx.coroutines.swing)
            implementation(libs.sqldelight.sqlite.driver)
        }
        val desktopTest by getting
        desktopTest.dependencies {
            implementation(libs.sqldelight.sqlite.driver)
        }
        if (androidSdkPresent) {
            androidMain.dependencies {
                implementation(libs.androidx.activity.compose)
                implementation(libs.sqldelight.android.driver)
                implementation(libs.glance.appwidget)
                implementation(libs.androidx.media)
                // Sync when leaving the app, and widget redraws, survive the app being closed.
                implementation(libs.androidx.work)
                // Sync (phase 7): Google sign-in and Firestore, in Mnemo's Firebase project.
                implementation(project.dependencies.platform(libs.firebase.bom))
                implementation(libs.firebase.auth)
                implementation(libs.firebase.firestore)
                implementation(libs.kotlinx.coroutines.play.services)
                implementation(libs.androidx.credentials)
                implementation(libs.androidx.credentials.play)
                implementation(libs.googleid)
            }
            // On-device tests (`make phone-test` with a phone attached). They run in the separate
            // test install (app.fasaha.debug), never in your real app.
            val androidInstrumentedTest by getting {
                dependencies {
                    implementation(libs.kotlin.test)
                    implementation(libs.kotlinx.coroutines.test)
                    implementation(libs.androidx.test.runner)
                    implementation(libs.androidx.test.junit)
                    implementation(libs.androidx.compose.ui.test.junit4)
                }
            }
        }
    }
}

/** Commits on the current branch: the Android version code, so every build is newer than the last. */
val gitCommitCount: Int =
    runCatching {
        providers
            .exec { commandLine("git", "rev-list", "--count", "HEAD") }
            .standardOutput.asText
            .get()
            .trim()
            .toInt()
    }.getOrDefault(1)

if (androidSdkPresent) {
    extensions.configure<com.android.build.api.dsl.ApplicationExtension>("android") {
        namespace = "app.fasaha"
        compileSdk = 37
        defaultConfig {
            applicationId = "app.fasaha"
            minSdk = 26
            targetSdk = 36
            versionCode = gitCommitCount
            versionName = "0.1.$gitCommitCount"
            testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
            manifestPlaceholders["appLabel"] = "Fasaha"
        }
        packaging {
            resources {
                excludes += "/META-INF/{AL2.0,LGPL2.1}"
                // GraalVM config shipped by the Claude SDK; unused on Android.
                excludes += "/META-INF/native-image/**"
                excludes += "/META-INF/*.version"
                excludes += "/kotlin/**"
                excludes += "/DebugProbesKt.bin"
            }
        }
        // Release key: keystore.properties (gitignored), or the debug key with -Pfasaha.signing=debug
        // (what scripts/release.sh uses, matching Mnemo's releases).
        val forceDebugKey = providers.gradleProperty("fasaha.signing").orNull == "debug"
        val keystoreProps =
            rootProject.file("keystore.properties").takeIf { it.exists() && !forceDebugKey }?.let { f ->
                Properties().also { p -> f.inputStream().use { p.load(it) } }
            }
        signingConfigs {
            if (keystoreProps != null) {
                create("release") {
                    storeFile = file(keystoreProps.getProperty("storeFile"))
                    storePassword = keystoreProps.getProperty("storePassword")
                    keyAlias = keystoreProps.getProperty("keyAlias")
                    keyPassword = keystoreProps.getProperty("keyPassword")
                }
            }
        }
        buildTypes {
            // Its own app next to the real one, with its own database; never offers updates.
            getByName("debug") {
                applicationIdSuffix = ".debug"
                manifestPlaceholders["appLabel"] = "Fasaha (test)"
            }
            getByName("release") {
                // Firebase settings from google-services.json (gitignored; downloaded from Mnemo's
                // Firebase project after adding app.fasaha to it), read here instead of via the
                // google-services plugin. Without the file the app builds with sync turned off.
                // Release only: the debug build is the on-device test install, which must never
                // sign in to the real account and push its test data over the synced library.
                file("google-services.json").takeIf { it.exists() }?.let { f ->
                    @Suppress("UNCHECKED_CAST")
                    val root = groovy.json.JsonSlurper().parse(f) as Map<String, Any?>
                    val info = root["project_info"] as Map<String, Any?>
                    // The file lists every app in the project (Mnemo too); take Fasaha's.
                    val client =
                        (root["client"] as List<Map<String, Any?>>).firstOrNull { c ->
                            val ci = c["client_info"] as Map<String, Any?>
                            (ci["android_client_info"] as Map<String, Any?>?)?.get("package_name") == "app.fasaha"
                        }
                    if (client != null) {
                        val appId = (client["client_info"] as Map<String, Any?>)["mobilesdk_app_id"] as String
                        val apiKey = ((client["api_key"] as List<Map<String, Any?>>).first())["current_key"] as String
                        val webClient =
                            (client["oauth_client"] as? List<Map<String, Any?>>)
                                .orEmpty()
                                .firstOrNull { it["client_type"] == 3 }
                                ?.get("client_id") as String?
                        resValue("string", "google_app_id", appId)
                        resValue("string", "google_api_key", apiKey)
                        resValue("string", "project_id", info["project_id"] as String)
                        resValue("string", "gcm_defaultSenderId", info["project_number"] as String)
                        (info["storage_bucket"] as String?)?.let { resValue("string", "google_storage_bucket", it) }
                        webClient?.let { resValue("string", "default_web_client_id", it) }
                    }
                }
                isMinifyEnabled = true
                isShrinkResources = true
                proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
                signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
            }
        }
        compileOptions {
            sourceCompatibility = JavaVersion.VERSION_21
            targetCompatibility = JavaVersion.VERSION_21
        }
    }
}

sqldelight {
    databases {
        create("FasahaDatabase") {
            packageName.set("app.fasaha.db")
            schemaOutputDirectory.set(file("src/commonMain/sqldelight/databases"))
            verifyMigrations.set(true)
        }
    }
}

compose.desktop {
    application {
        mainClass = "app.fasaha.MainKt"
        javaHome =
            javaToolchains
                .launcherFor { languageVersion.set(JavaLanguageVersion.of(21)) }
                .get()
                .metadata.installationPath.asFile.absolutePath
        nativeDistributions {
            targetFormats(TargetFormat.Deb)
            packageName = "Fasaha"
            packageVersion = "0.1.0"
        }
    }
}

ktlint {
    android.set(false)
    filter { exclude { it.file.path.contains("/build/") } }
}

tasks.withType<Test>().configureEach {
    systemProperty(
        "fasaha.dataDir",
        layout.buildDirectory
            .dir("test-data")
            .get()
            .asFile.absolutePath,
    )
}

tasks.withType<Test>().configureEach {
    systemProperty("fasaha.repoDir", rootProject.projectDir.absolutePath)
}

// Story catalog tools (desktop code in `tools/`), run by `make catalog` and `make catalog-scan`.
val desktopMainCompilation = kotlin.jvm("desktop").compilations.getByName("main")

fun registerTool(
    name: String,
    mainClassName: String,
    vararg extraArgs: String,
) = tasks.register<JavaExec>(name) {
    group = "fasaha"
    classpath = files(desktopMainCompilation.output.allOutputs, desktopMainCompilation.runtimeDependencyFiles)
    mainClass.set(mainClassName)
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(21)) })
    args(rootProject.projectDir.absolutePath, *extraArgs)
}

registerTool("exportCatalog", "app.fasaha.tools.CatalogBuilderKt", (findProperty("catalogOut") as String?) ?: "catalog")
registerTool("scanCatalog", "app.fasaha.tools.ScanStoriesKt")
