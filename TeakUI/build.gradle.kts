plugins {
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.composeCompiler)
}

val adaptiveRevision = rootProject.file("gradle/adaptive-teakui/revision").readText().trim()
val adaptiveSource = rootProject.file(".local/AdaptiveTeakUI-$adaptiveRevision")

// Hyper 渲染器直接使用 bdFun 持续维护的玻璃与导航实现，APK 中只保留一份。
abstract class PrepareAdaptiveHyper : Sync() {
    @get:OutputDirectory abstract val output: DirectoryProperty
}

val prepareAdaptiveHyper = tasks.register<PrepareAdaptiveHyper>("prepareAdaptiveHyper") {
    from(adaptiveSource.resolve("theme-hyper/src/main/kotlin")) {
        include("com/aritxonly/teakui/hyper/*.kt")
        include("**/ImmersiveTextTabRow.kt", "**/TeakNavigationRail.kt", "**/TeakGlassFloatingActionButton.kt")
    }
    from(adaptiveSource.resolve("teakui/src/main/kotlin"))
    output.set(layout.buildDirectory.dir("generated/adaptiveHyper/kotlin"))
    into(output)
}

android {
    namespace = "com.aritxonly.teak.common"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }
    buildToolsVersion = "37.0.0"

    defaultConfig {
        minSdk = 33
        consumerProguardFiles("consumer-rules.pro")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        compose = true
    }
}

androidComponents.onVariants { variant ->
    variant.sources.kotlin?.addGeneratedSourceDirectory(prepareAdaptiveHyper, PrepareAdaptiveHyper::output)
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    add("kotlinCompilerPluginClasspath", libs.adaptive.segment.compiler)
    api(libs.adaptive.adapter)
    implementation(libs.adaptive.theme.color)
    implementation(libs.coui.ui)
    implementation(libs.coui.preference)
    implementation(libs.coui.blur)
    testImplementation("junit:junit:4.13.2")
    // Public API exposes Compose / Miuix types (Backdrop, Shape, MiuixTheme colors).
    api(libs.compose.runtime)
    api(libs.compose.foundation)
    api(libs.compose.ui)
    api(libs.compose.animation)
    api(libs.compose.material3)
    api(libs.miuix.ui)
    api(libs.miuix.preference)
    api(libs.miuix.glass)
    api(libs.miuix.nav)
    api(libs.miuix.blur)
    api(libs.miuix.icons)
    api(libs.kyant.shapes)

    implementation(libs.coroutines.android)
    implementation(libs.androidx.activity.compose)
}
