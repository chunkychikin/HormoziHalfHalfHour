plugins {
    alias(libs.plugins.kotlin.multiplatform)
}


// Fixtures have one home: specs/fixtures. This task turns them into Kotlin
// string constants so common tests on every platform can read them.
val fixturesDir = rootProject.layout.projectDirectory.dir("specs/fixtures")
val generateFixtures = tasks.register("generateFixtures") {
    val out = layout.buildDirectory.dir("generated/fixtures/kotlin")
    inputs.dir(fixturesDir)
    outputs.dir(out)
    doLast {
        val dir = out.get().asFile.resolve("app/halfhalfhour/tracker/testing")
        dir.mkdirs()
        val files = fixturesDir.asFile.listFiles()!!.filter { it.isFile }.sortedBy { it.name }
        val body = files.joinToString("\n") { f ->
            val name = f.name.substringBeforeLast('.').uppercase().replace(Regex("[^A-Z0-9]"), "_") +
                "_" + f.extension.uppercase()
            val text = f.readText().replace("$", "\${'$'}")
            "    const val $name: String = \"\"\"$text\"\"\""
        }
        dir.resolve("FixtureFiles.kt").writeText(
            "package app.halfhalfhour.tracker.testing\n\n" +
                "/** Generated from specs/fixtures. Do not edit. */\n" +
                "object FixtureFiles {\n$body\n}\n"
        )
    }
}

kotlin {
    jvm()
    iosArm64()
    iosSimulatorArm64()

    compilerOptions {
        optIn.add("kotlin.time.ExperimentalTime")
    }

    sourceSets {
        commonMain {
            kotlin.srcDir(generateFixtures)
            dependencies {
                api(projects.core.model)
                api(projects.core.data)
                api(libs.kotlinx.serialization.json)
            }
        }
    }
}
