import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.roborazzi)
}

kotlin {
    android {
        namespace = "live.undercroft.designsystem"
        compileSdk {
            version =
                release(libs.versions.android.compileSdk.get().toInt()) {
                    minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
                }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
        // Compose resources (the strings) ship as Android assets.
        androidResources.enable = true
        withHostTest {
            // Robolectric reads the merged resources and assets, so the screenshot tests see
            // the Compose resources.
            isIncludeAndroidResources = true
        }
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            api(projects.core)
            // The components take the SDK's models (CatchCard, Summary, Attribution, ...), so
            // they are part of this module's API. core keeps the SDK as implementation.
            api(libs.undercroft.client)
            api(libs.compose.runtime)
            api(libs.compose.foundation)
            api(libs.compose.material3)
            implementation(libs.compose.components.resources)
            // The Ofcom logo fetch. The engine comes from the SDK (OkHttp on Android, Darwin on iOS).
            implementation(libs.ktor.client.core)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
        getByName("androidHostTest").dependencies {
            implementation(libs.junit)
            implementation(libs.robolectric)
            implementation(libs.roborazzi)
            implementation(libs.roborazzi.compose)
        }
    }
}

compose.resources {
    publicResClass = false
    packageOfResClass = "live.undercroft.designsystem.resources"
}

tasks.withType<Test>().configureEach {
    // The screenshot tests decode the shared fixtures straight from fixtures/.
    val fixtures = rootProject.layout.projectDirectory.dir("fixtures")
    inputs.dir(fixtures).withPropertyName("fixtures").withPathSensitivity(PathSensitivity.RELATIVE)
    systemProperty("undercroft.fixtures", fixtures.asFile.absolutePath)
    // The goldens the tests compare against (or rewrite). Without this, a changed golden
    // leaves the test task up to date, or served from the build cache, and nothing is compared.
    inputs
        .files(layout.projectDirectory.dir("screenshots"))
        .withPropertyName("goldens")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}
