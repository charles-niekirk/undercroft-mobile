import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "live.undercroft.app"
    compileSdk {
        version =
            release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
    }

    defaultConfig {
        applicationId = "live.undercroft.app"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

// Debug builds may prefill Settings with `undercroft.apiKey` from the root
// local.properties (gitignored). The key reaches only the debug variant, through a
// generated source; release builds take src/release's null and never read the file.
abstract class GenerateDebugApiKey : DefaultTask() {
    @get:InputFile
    @get:Optional
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val localProperties: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val properties = Properties()
        localProperties.orNull?.asFile?.reader()?.use(properties::load)
        val key = properties.getProperty("undercroft.apiKey")?.trim()?.takeIf { it.isNotEmpty() }
        if (key != null && !Regex("uc_live_[0-9a-f]{12}_[0-9a-f]{64}").matches(key)) {
            // Never echo the value.
            throw GradleException(
                "undercroft.apiKey in local.properties isn't a well-formed key " +
                    "(uc_live_, 12 lowercase hex digits, an underscore and 64 more).",
            )
        }
        val value = if (key == null) "null" else "\"$key\""
        val dir = outputDir.get().asFile.resolve("live/undercroft/app/android")
        dir.deleteRecursively()
        dir.mkdirs()
        dir.resolve("DebugApiKey.kt").writeText(
            """
            |package live.undercroft.app.android
            |
            |/** Generated from local.properties for the debug build only. */
            |internal val DEBUG_API_KEY: String? = $value
            |
            """.trimMargin(),
        )
    }
}

val generateDebugApiKey =
    tasks.register<GenerateDebugApiKey>("generateDebugApiKey") {
        val file = rootProject.layout.projectDirectory.file("local.properties")
        if (file.asFile.exists()) localProperties.set(file)
        outputDir.set(layout.buildDirectory.dir("generated/debugApiKey"))
    }

androidComponents {
    onVariants(selector().withBuildType("debug")) { variant ->
        variant.sources.kotlin?.addGeneratedSourceDirectory(generateDebugApiKey, GenerateDebugApiKey::outputDir)
    }
}

dependencies {
    implementation(projects.composeApp)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    // The map engine (MapLibre Native) for the report map.
    runtimeOnly(libs.maplibre.compose.runtime.opengl.android)
}
