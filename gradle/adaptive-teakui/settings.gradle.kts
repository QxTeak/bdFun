pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
    // 外部模块按宿主版本目录编译，页面和组件库使用同一套 Compose、Miuix。
    versionCatalogs { create("libs") { from(files("../libs.versions.toml")) } }
}

rootProject.name = "adaptive-teakui"
val revision = file("revision").readText().trim()
val source = file("../../.local/AdaptiveTeakUI-$revision")
check(source.resolve("teakui/build.gradle.kts").isFile) {
    "Run python3 tools/setup-adaptive-teakui.py from the bdFun checkout"
}
listOf("adapter", "theme-color", "segment-compiler").forEach { module ->
    include(":$module")
    project(":$module").projectDir = source.resolve(module)
}
