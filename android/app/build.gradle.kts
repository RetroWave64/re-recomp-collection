plugins {
    id("com.android.application")
}

// The collection holds every game of the recomp projects in one app. Each game stays in its own
// repository, next to this one (or set RECOMP_PROJECTS to the folder that holds them):
//   re2-recomp   Resident Evil 2: Leon (libleon.so) and Claire (libclaire.so)
//   re3-recomp   Resident Evil 3 (libmain.so) and The Mercenaries (libmerce.so)
// Build each game's native libraries there first (its tools/build_android.sh). This build takes
// the games' Java and libraries from those repositories as they are; nothing is copied in here.
// The libraries hold the games' code, so this APK is for your own devices only.
val projects = (System.getenv("RECOMP_PROJECTS") ?: rootProject.file("../..").path).let { File(it) }
val re2 = projects.resolve("re2-recomp")
val re3 = projects.resolve("re3-recomp")

/** A game's exe checksum, written by its tools/lift.py: its setup screen only accepts that exe. */
fun sha(f: File) = if (f.isFile) f.readText().trim() else ""

/** Each game's BuildConfig, as its own build makes it, with the game's subfolder of this app's
 *  files folder (GAME_SUBDIR: its files, saves and settings stay apart from the others'). */
val gameConfigs = mapOf(
    "com/re2thor/game" to mapOf(
        "boolean ON_DEVICE" to "false",
        "String LEON_EXE_SHA256" to "\"${sha(re2.resolve("gen/leon/exe.sha256"))}\"",
        "String CLAIRE_EXE_SHA256" to "\"${sha(re2.resolve("gen/claire/exe.sha256"))}\"",
        "String GAME_SUBDIR" to "\"re2\""),
    "com/re3thor/game" to mapOf(
        "boolean ON_DEVICE" to "false",
        "String GAME_EXE_SHA256" to "\"${sha(re3.resolve("gen/exe.sha256"))}\"",
        "String MERCE_EXE_SHA256" to "\"${sha(re3.resolve("gen/merce/exe.sha256"))}\"",
        "String GAME_SUBDIR" to "\"re3\""))

val collected = layout.buildDirectory.dir("collected").get().asFile

// The games' Java. Both carry the same SDL 2.32.10 Java (org.libsdl.app); RE2's copy is used.
val collectJava = tasks.register<Sync>("collectJava") {
    from(re2.resolve("android/app/src/main/java"))
    from(re3.resolve("android/app/src/main/java")) { exclude("org/libsdl/**") }
    into(collected.resolve("java"))
}

val gameBuildConfig = tasks.register("gameBuildConfig") {
    val out = collected.resolve("config")
    val text = gameConfigs.mapValues { (dir, fields) ->
        "package ${dir.replace('/', '.')};\n\n/** Made by the collection's build (app/build.gradle.kts). */\n" +
            "public final class BuildConfig {\n" +
            fields.entries.joinToString("") { (k, v) -> "    public static final $k = $v;\n" } + "}\n"
    }
    inputs.property("text", text.toString())
    outputs.dir(out)
    doLast {
        out.deleteRecursively()
        text.forEach { (dir, src) -> out.resolve(dir).apply { mkdirs() }.resolve("BuildConfig.java").writeText(src) }
    }
}

// The games' native libraries: one libSDL2.so (both games build the same SDL 2.32.10) and each
// game's own.
val collectLibs = tasks.register<Sync>("collectLibs") {
    from(re2.resolve("build/jniLibs"))
    from(re3.resolve("build/jniLibs")) { exclude("**/libSDL2.so") }
    into(collected.resolve("jniLibs"))
}

android {
    namespace = "com.rethor.collection"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.rethor.collection"
        minSdk = 30
        targetSdk = 36
        versionCode = 100                      // major * 10000 + minor * 100 + patch
        versionName = "0.1.0"
        ndk { abiFilters += listOf("arm64-v8a") }
    }

    lint { checkReleaseBuilds = false }

    sourceSets {
        getByName("main") {
            java.directories.add(collected.resolve("java").path)
            java.directories.add(collected.resolve("config").path)
            jniLibs.directories.add(collected.resolve("jniLibs").path)
        }
    }

    packaging { jniLibs { useLegacyPackaging = true } }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

tasks.named("preBuild") { dependsOn(collectJava, gameBuildConfig, collectLibs) }

// Stop early, with a clear message, when a game's repository or libraries are missing.
tasks.named("preBuild") {
    doFirst {
        for ((dir, libs) in listOf(re2 to listOf("libleon.so", "libclaire.so"), re3 to listOf("libmain.so", "libmerce.so"))) {
            if (!dir.isDirectory) throw GradleException("${dir.name} not found in $projects (set RECOMP_PROJECTS)")
            for (lib in libs) if (!dir.resolve("build/jniLibs/arm64-v8a/$lib").isFile)
                throw GradleException("$lib missing: run tools/build_android.sh in ${dir.name} first")
        }
    }
}
