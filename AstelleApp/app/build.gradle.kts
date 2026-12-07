import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

// 签名配置从 keystore.properties 读（**不进仓库**，见 .gitignore）。
// 文件缺失时 signingConfigs 为空 —— 别人 clone 下来照样能 debug 构建，不因为缺密钥而炸
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "com.astelle.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.astelle.app"
        minSdk = 26
        targetSdk = 36
        // versionCode 由版本号推导：1.20.1 → 1*10000 + 20*100 + 1 = 12001。
        // Android 要求它单调递增且是整数，手工填容易和 versionName 对不上
        versionCode = 12102
        versionName = "1.21.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (keystoreProps.isNotEmpty()) {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // 个人项目：**先不混淆**。R8 会咬 Room/Hilt/Markdown 的反射点，
            // 一旦漏 keep 规则就是"装上去才崩"的 bug；包 19MB 也不疼。
            // 真要上架再开，并且必须真机跑一遍日记/回收站/导出。
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    // release 不跑 lintVital：它要额外拉 lint-gradle 包，个人项目每条命令都等下载不值。
    // 真要查 lint 还是手动跑 `./gradlew :app:lintDebug`
    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
        // 让代码里能读到 BuildConfig.DEBUG：
        // 示例笔记只在 debug 构建写入，release 包不会带上它
        buildConfig = true
    }
}

dependencies {

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.compose.markdown)
    // Markwon 的表格扩展：compose-markdown 是用 implementation 引的，编译期看不见。
    // 我们要拿 TableRowSpan 修表格行高 bug（见 MarkdownBody.fixTableRelayout），
    // 所以显式声明一份 —— 版本必须和 compose-markdown 内置的一致（4.6.2），否则类冲突
    implementation("io.noties.markwon:ext-tables:4.6.2")
    implementation(libs.coil.compose)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)

    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
