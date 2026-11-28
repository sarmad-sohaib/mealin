import java.util.Locale
import java.util.zip.ZipFile
import org.gradle.api.tasks.testing.Test
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.targets.native.tasks.KotlinNativeSimulatorTest

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.sqldelight)
}

kotlin {
    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "SharedLogic"
            isStatic = true
        }
    }
    android {
       namespace = "com.sarmad.mealin.sharedLogic"
       compileSdk = libs.versions.android.compileSdk.get().toInt()
       minSdk = libs.versions.android.minSdk.get().toInt()
       compilerOptions {
           jvmTarget = JvmTarget.JVM_11
       }
       androidResources {
           enable = true
       }
       withHostTest {
           isIncludeAndroidResources = true
       }
    }
    sourceSets {
        commonMain.dependencies {
            implementation(libs.sqldelight.runtime)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.androidx.sqlite.bundled)
        }
        androidMain.dependencies {
            implementation(libs.androidx.sqlite.bundled)
        }
        iosMain.dependencies {
            implementation(libs.androidx.sqlite.bundled)
        }
    }
}

sqldelight {
    databases {
        register("CatalogDatabase") {
            packageName.set("com.sarmad.mealin.db")
            srcDirs("src/commonMain/sqldelight/catalog")
        }
        register("UserDatabase") {
            packageName.set("com.sarmad.mealin.db")
            srcDirs("src/commonMain/sqldelight/user")
        }
    }
}

// Host-test native library: docs/decisions/2026-11-29-common-test-in-memory-driver.md
val sqliteBundledJvm: Configuration = configurations.create("sqliteBundledJvm") {
    isCanBeConsumed = false
    isCanBeResolved = true
}

dependencies {
    add(sqliteBundledJvm.name, libs.androidx.sqlite.bundled.jvm)
}

tasks.withType<Test>().configureEach {
    if (name != "testAndroidHostTest") {
        return@configureEach
    }
    val os = System.getProperty("os.name").lowercase(Locale.US)
    val arch = System.getProperty("os.arch").lowercase(Locale.US)
    val resourcePath = when {
        (os.contains("mac") || os.contains("darwin")) && (arch == "aarch64" || arch == "arm64") ->
            "natives/osx_arm64/libsqliteJni.dylib"
        os.contains("linux") && (arch == "amd64" || arch == "x86_64") ->
            "natives/linux_x64/libsqliteJni.so"
        os.contains("linux") && (arch == "aarch64" || arch == "arm64") ->
            "natives/linux_arm64/libsqliteJni.so"
        else -> error("No bundled SQLite host binary for $os $arch")
    }
    val fileName = resourcePath.substringAfterLast('/')
    val outputDir = layout.buildDirectory.dir("sqlite-host")
    inputs.files(configurations.named("sqliteBundledJvm"))
    doFirst {
        val jar = inputs.files.single { it.name.startsWith("sqlite-bundled-jvm") }
        val directory = outputDir.get().asFile
        directory.mkdirs()
        ZipFile(jar).use { zip ->
            val entry = zip.getEntry(resourcePath)
                ?: error("Missing $resourcePath in ${jar.name}")
            zip.getInputStream(entry).use { input ->
                directory.resolve(fileName).outputStream().use { output ->
                    input.copyTo(output)
                }
            }
        }
    }
    systemProperty("androidx.sqlite.driver.bundled.path", outputDir.get().asFile.absolutePath)
    systemProperty("androidx.sqlite.driver.bundled.name", fileName)
    // Catalog bundle: docs/decisions/2026-11-29-host-and-simulator-open-the-repo-catalog.md
    systemProperty("mealin.bundled.catalog", rootProject.file("catalog/catalog.db").absolutePath)
    systemProperty("mealin.bundled.checksum", rootProject.file("catalog/catalog.db.sha256").absolutePath)
}

tasks.withType<KotlinNativeSimulatorTest>().configureEach {
    if (name != "iosSimulatorArm64Test") {
        return@configureEach
    }
    environment(
        "SIMCTL_CHILD_MEALIN_BUNDLED_CATALOG",
        rootProject.file("catalog/catalog.db").absolutePath,
    )
    environment(
        "SIMCTL_CHILD_MEALIN_BUNDLED_CHECKSUM",
        rootProject.file("catalog/catalog.db.sha256").absolutePath,
    )
}