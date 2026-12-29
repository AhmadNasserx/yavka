plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

kotlin {
    listOf(
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "YavkaShared"
            isStatic = true
            binaryOption("bundleId", "app.yavka.shared")
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:engine"))
            implementation(project(":core:design"))
            implementation(project(":feature:home"))

            implementation(libs.compose.mp.runtime)
            implementation(libs.compose.mp.foundation)
            implementation(libs.compose.mp.ui)
            implementation(libs.compose.mp.material3)
            implementation(libs.kotlinx.serialization.json)
        }
    }
}
