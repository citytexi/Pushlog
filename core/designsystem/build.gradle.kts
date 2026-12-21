plugins {
    id("starter.android.library")
    id("starter.android.compose")
    id("starter.android.screenshot")
}

android {
    namespace = "com.citytexi.pushlog.core.designsystem"
}

dependencies {
    implementation(project(":core:ui"))
    // lerp를 직접 쓴다. BOM이 버전을 정한다.
    implementation(libs.androidx.compose.ui.util)
    // 오버레이 창의 시스템 바 아이콘 밝기를 API 26부터 맞춘다(WindowInsetsControllerCompat).
    implementation(libs.androidx.core.ktx)
}
