plugins {
    alias(libs.plugins.myaiskills.kmp.library)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.data)
            api(projects.core.scan)
            implementation(libs.koin.core)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.turbine)
        }
        jvmTest.dependencies {
            implementation(projects.core.database)
            implementation(libs.androidx.sqlite.bundled)
            implementation(libs.koin.core)
        }
    }
}
