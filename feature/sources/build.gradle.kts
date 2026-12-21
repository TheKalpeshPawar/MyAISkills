plugins {
    alias(libs.plugins.myaiskills.cmp.feature)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.catalogue)
            implementation(projects.core.data)
            implementation(projects.core.scan)
            implementation(projects.core.sync)
            implementation(libs.filekit.dialogs.compose)
            implementation(libs.koin.core)
        }
        jvmTest.dependencies {
            implementation(libs.compose.ui.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

compose.resources {
    packageOfResClass = "com.thekalpeshpawar.myaiskills.feature.sources.resources"
}
