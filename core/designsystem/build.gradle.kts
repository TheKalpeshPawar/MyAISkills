plugins {
    alias(libs.plugins.myaiskills.cmp.library)
}

kotlin {
    sourceSets {
        jvmTest.dependencies {
            implementation(libs.compose.ui.test)
            implementation(libs.kotlinx.serialization.json)
        }
    }
}

compose.resources {
    packageOfResClass = "com.thekalpeshpawar.myaiskills.core.designsystem.resources"
}
