plugins {
    alias(libs.plugins.myaiskills.kmp.library)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.catalogue)
            api(projects.core.common)
            api(projects.core.model)
            implementation(libs.koin.core)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
        }
        jvmTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
