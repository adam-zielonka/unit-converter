import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.kotlinxSerialization)
}

/** Embeds a directory of JSON files as string constants, so every platform reads them synchronously. */
abstract class EmbedJsonTask : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val inputDir: DirectoryProperty

    @get:Input
    abstract val packageName: Property<String>

    @get:Input
    abstract val objectName: Property<String>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val files = inputDir.get().asFile.listFiles { file -> file.extension == "json" }.orEmpty().sortedBy { it.name }
        val entries = files.joinToString(",\n") { file ->
            val literal = file.readText().replace("\r\n", "\n").map { char ->
                when (char) {
                    '\\' -> "\\\\"
                    '"' -> "\\\""
                    '$' -> "\\$"
                    '\n' -> "\\n"
                    '\t' -> "\\t"
                    else -> char.toString()
                }
            }.joinToString("")
            "        \"${file.nameWithoutExtension}\" to \"$literal\""
        }
        val pkg = packageName.get()
        val target = outputDir.get().asFile.resolve(pkg.replace('.', '/'))
        target.mkdirs()
        target.resolve("${objectName.get()}.kt").writeText(
            "// Generated from ${inputDir.get().asFile.name}/*.json. Do not edit.\n" +
                "package $pkg\n\n" +
                "internal object ${objectName.get()} {\n" +
                "    val files: Map<String, String> = linkedMapOf(\n$entries\n    )\n}\n",
        )
    }
}

val embedBuiltInConverters by tasks.registering(EmbedJsonTask::class) {
    inputDir = rootProject.layout.projectDirectory.dir("converters")
    packageName = "pro.adamzielonka.converter.core.catalog"
    objectName = "BuiltInConverterFiles"
    outputDir = layout.buildDirectory.dir("generated/converters/kotlin")
}

val embedBuiltInTranslations by tasks.registering(EmbedJsonTask::class) {
    inputDir = rootProject.layout.projectDirectory.dir("converters/translations")
    packageName = "pro.adamzielonka.converter.core.catalog"
    objectName = "BuiltInTranslationFiles"
    outputDir = layout.buildDirectory.dir("generated/translations/kotlin")
}

val embedLegacyConverters by tasks.registering(EmbedJsonTask::class) {
    inputDir = rootProject.layout.projectDirectory.dir("legacy/v1-converters")
    packageName = "pro.adamzielonka.converter.core.legacy"
    objectName = "LegacyConverterFiles"
    outputDir = layout.buildDirectory.dir("generated/legacy/kotlin")
}

kotlin {
    jvm {
        compilerOptions {
            jvmTarget = JvmTarget.JVM_17
        }
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        nodejs()
    }

    sourceSets {
        commonMain {
            kotlin.srcDir(embedBuiltInConverters.map { it.outputDir })
            kotlin.srcDir(embedBuiltInTranslations.map { it.outputDir })
            kotlin.srcDir(embedLegacyConverters.map { it.outputDir })
            dependencies {
                implementation(libs.bignum)
                implementation(libs.kotlinx.serialization.json)
                implementation(libs.snakeyaml.engine.kmp)
            }
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
