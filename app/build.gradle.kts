import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    id("com.android.application")
    alias(libs.plugins.kotlin.compose)
}

fun gitOutput(vararg args: String) = providers.exec {
    commandLine("git", *args)
    workingDir = rootProject.rootDir
    isIgnoreExitValue = true
}.standardOutput.asText.map { it.trim() }

val gitCommitHashProvider = gitOutput("rev-parse", "--short", "HEAD").map { it.ifEmpty { "unknown" } }
val gitCommitDateProvider = gitOutput("log", "-1", "--format=%ct").map { it.ifEmpty { "0" } }

android {
    namespace = "io.github.a092devs.nexfusion.core"

    defaultConfig {
        applicationId = "io.github.a092devs.nexfusion"
        versionCode = rootProject.extra["appVersionCode"].toString().toInt()
        versionName = rootProject.extra["appVersionName"].toString()
        buildConfigField("String", "COMMIT_HASH", "\"${gitCommitHashProvider.get()}\"")
        buildConfigField("long", "COMMIT_DATE", "${gitCommitDateProvider.get()}L")
        // GitHub repository checked for updates and used as the default patch source.
        // Builds by GitHub Actions of a fork use the fork's releases.
        val updateRepository = providers.environmentVariable("GITHUB_REPOSITORY").getOrElse("a092devs/NexFusion")
        buildConfigField("String", "UPDATE_REPOSITORY", "\"$updateRepository\"")

        val resDir = file("src/main/res")
        val discoveredLanguages = buildList {
            add("en")
            resDir.listFiles()
                ?.filter { it.isDirectory && it.name.startsWith("values-") && File(it, "strings.xml").exists() }
                ?.mapNotNull { dir ->
                    val qualifier = dir.name.removePrefix("values-")
                    when {
                        qualifier.startsWith("b+") -> qualifier.removePrefix("b+").replace("+", "-")
                        qualifier.contains("-r") -> qualifier.replace("-r", "-")
                        qualifier.matches(Regex("[a-z]{2,3}")) -> qualifier
                        else -> null
                    }
                }
                ?.sorted()
                ?.forEach { if (it !in this) add(it) }
        }
        buildConfigField(
            "String[]",
            "SUPPORTED_LANGUAGES",
            "new String[]{${discoveredLanguages.joinToString(",") { "\"$it\"" }}}",
        )
    }
    val ksFile = rootProject.file("signing.properties")
    signingConfigs {
        if (ksFile.exists()) {
            create("release") {
                val properties = Properties().apply {
                    ksFile.inputStream().use { load(it) }
                }

                storePassword = properties["KEYSTORE_PASSWORD"] as String
                keyAlias = properties["KEYSTORE_ALIAS"] as String
                keyPassword = properties["KEYSTORE_ALIAS_PASSWORD"] as String
                storeFile = file(properties["KEYSTORE_FILE"] as String)
            }
        }
    }
    buildFeatures {
        buildConfig = true
        compose = true
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro"
            )
            // Without a keystore, release builds (e.g. CI pre-releases) are signed with the debug key.
            signingConfig = signingConfigs.getByName(if (ksFile.exists()) "release" else "debug")
        }
        debug {
            signingConfig = signingConfigs.getByName(if (ksFile.exists()) "release" else "debug")
        }
    }

    packaging {
        resources {
            excludes += "META-INF/*.version"
            merges += "META-INF/xposed/*"
        }
    }

    lint {
        checkReleaseBuilds = false
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        freeCompilerArgs.addAll(
            "-Xno-param-assertions",
            "-Xno-receiver-assertions",
            "-Xno-call-assertions",
            "-Xcontext-parameters"
        )
        jvmTarget = JvmTarget.JVM_17
    }
}

dependencies {
    implementation(project(":patcher")) {
        exclude(group = "io.github.libxposed", module = "api")
    }
    compileOnly(libs.libxposed.api)
    implementation(libs.libxposed.service)
    // Rewrites bundle code for frameworks that rename the Xposed API.
    implementation(libs.dexlib2)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.navigation.compose)
    implementation(libs.work.runtime)

    implementation(libs.miuix.ui)
    implementation(libs.miuix.blur)
    implementation(libs.miuix.icons)
    implementation(libs.miuix.preference)
    implementation(libs.blur.compose)
    // Palette generation from seed colours, shared with the Miuix theme engine.
    implementation(libs.material.kolor.utilities)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    providers.systemProperty("bundle").orNull?.let { systemProperty("bundle", it) }
}

dependencies {
    testImplementation(kotlin("test-junit5"))
    testImplementation("org.json:json:20240303")
}
