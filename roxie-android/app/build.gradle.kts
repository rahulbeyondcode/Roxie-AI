import java.security.MessageDigest
import java.util.HexFormat
import javax.inject.Inject

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

@CacheableTask
abstract class PrepareSpeechModel : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val archive: RegularFileProperty

    @get:OutputDirectory
    abstract val assets: DirectoryProperty

    @get:Inject
    abstract val archives: ArchiveOperations

    @get:Inject
    abstract val files: FileSystemOperations

    @TaskAction
    fun extract() {
        val zip = archive.get().asFile
        val digest = MessageDigest.getInstance("SHA-256")
        zip.inputStream().buffered().use { input ->
            val buffer = ByteArray(8_192)
            var size = input.read(buffer)
            while (size != -1) {
                digest.update(buffer, 0, size)
                size = input.read(buffer)
            }
        }
        val checksum = HexFormat.of().formatHex(digest.digest())
        check(checksum == "30f26242c4eb449f948e42cb302dd7a686cb29a3423a8367f99ff41780942498") {
            "Unexpected checksum for the Vosk speech model"
        }
        files.sync {
            from(archives.zipTree(zip))
            into(assets)
        }
    }
}

val speechModel by configurations.creating {
    isCanBeConsumed = false
    isTransitive = false
}

android {
    namespace = "dev.roxie.chat"
    compileSdk = 36

    defaultConfig {
        applicationId = "dev.roxie.chat"
        minSdk = 28
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        ndk.abiFilters += setOf("arm64-v8a", "armeabi-v7a", "x86", "x86_64")
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

androidComponents {
    onVariants { variant ->
        val variantName = variant.name.replaceFirstChar { it.uppercaseChar() }
        val prepareModel = tasks.register<PrepareSpeechModel>("prepare${variantName}SpeechModel") {
            archive.fileProvider(speechModel.elements.map { it.single().asFile })
        }
        variant.sources.assets?.addGeneratedSourceDirectory(prepareModel, PrepareSpeechModel::assets)
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.08.01"))
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.9.3")
    implementation("org.commonmark:commonmark:0.24.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("com.alphacephei:vosk-android:0.3.75")
    speechModel("org.vosk:vosk-model-small-en-us:0.15@zip")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
    testImplementation("org.json:json:20240303")
}
