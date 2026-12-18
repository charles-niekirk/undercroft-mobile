rootProject.name = "undercroft-mobile"

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

// The API repo's Kotlin SDK, built from source at the submodule's pinned commit. Gradle
// substitutes `undercroft:undercroft-client` with it. Only sdks/kotlin is built.
includeBuild("sdk/undercroft/sdks/kotlin")

// Kotlin, Ktor, kotlinx.serialization, coroutines and kotlinx-datetime must equal the SDK's
// pins: the SDK and this build both apply the Kotlin plugin, and a mismatch loads two
// copies of it. Bump them in the API repo first, then move the submodule.
run {
    val sdkCatalog = file("sdk/undercroft/sdks/kotlin/gradle/libs.versions.toml")
    if (!sdkCatalog.exists()) {
        throw GradleException("sdk/undercroft is missing. Run: git submodule update --init")
    }
    fun versions(catalog: File): Map<String, String> =
        catalog
            .readLines()
            .dropWhile { it.trim() != "[versions]" }
            .drop(1)
            .takeWhile { !it.trim().startsWith("[") }
            .mapNotNull { Regex("""^\s*([\w-]+)\s*=\s*"([^"]+)"""").find(it) }
            .associate { it.groupValues[1] to it.groupValues[2] }
    val ours = versions(file("gradle/libs.versions.toml"))
    val sdk = versions(sdkCatalog)
    val mismatches =
        listOf("kotlin", "ktor", "kotlinx-serialization", "kotlinx-coroutines", "kotlinx-datetime")
            .filter { ours[it] != sdk[it] }
            .map { "$it: ours ${ours[it]}, SDK ${sdk[it]}" }
    if (mismatches.isNotEmpty()) {
        throw GradleException(
            "gradle/libs.versions.toml must match the SDK's pins: " + mismatches.joinToString("; "),
        )
    }
}

include(":core")
include(":designsystem")
include(":composeApp")
include(":androidApp")
