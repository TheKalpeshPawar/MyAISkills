plugins {
    alias(libs.plugins.myaiskills.kmp.library)
    alias(libs.plugins.myaiskills.room)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.model)
            implementation(libs.koin.core)
            implementation(libs.kotlinx.coroutines.core)
        }
    }
}
