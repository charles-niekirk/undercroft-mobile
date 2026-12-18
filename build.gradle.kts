import org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask
import org.jlleitschuh.gradle.ktlint.KtlintExtension

plugins {
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    alias(libs.plugins.metro) apply false
    alias(libs.plugins.ktlint)
}

val ktlintVersion = libs.versions.ktlint.cli
val composeRulesKtlint = libs.compose.rules.ktlint

// Our modules only. The SDK arrives as an included build (0.4) and is not a subproject,
// so its generated code keeps its own lint and warning settings.
subprojects {
    apply(plugin = "org.jlleitschuh.gradle.ktlint")

    extensions.configure<KtlintExtension> {
        version.set(ktlintVersion)
    }
    dependencies {
        "ktlintRuleset"(composeRulesKtlint)
    }

    tasks.withType<KotlinCompilationTask<*>>().configureEach {
        compilerOptions.allWarningsAsErrors.set(true)
    }
}
