plugins {
    alias(libs.plugins.myaiskills.cmp.library)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.common)
            api(projects.core.model)
            implementation(projects.core.designsystem)
            implementation(projects.core.scan)
            implementation(libs.kotlinx.coroutines.core)
        }
    }
}

compose.resources {
    packageOfResClass = "com.thekalpeshpawar.myaiskills.core.ui.resources"
}
