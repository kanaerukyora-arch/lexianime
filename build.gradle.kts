plugins{id("com.android.application") version "8.7.3";id("org.jetbrains.kotlin.android") version "2.0.21";id("org.jetbrains.kotlin.plugin.compose") version "2.0.21"}
val fonts=tasks.register<Copy>("flatFonts"){from(projectDir){include("*.ttf")};into(layout.buildDirectory.dir("flat"))}
android{namespace="lexi";compileSdk=35
 defaultConfig{applicationId="com.lexianime.app";minSdk=26;targetSdk=35;versionCode=1;versionName="1.0"}
 sourceSets["main"].apply{manifest.srcFile("AndroidManifest.xml");assets.srcDir(layout.buildDirectory.dir("flat"))}
 compileOptions{sourceCompatibility=JavaVersion.VERSION_17;targetCompatibility=JavaVersion.VERSION_17}
 buildFeatures{compose=true}}
kotlin{jvmToolchain(17)}
android.sourceSets["main"].java.srcDir(".")
tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach{setSource(fileTree(projectDir){include("*.kt")})}
tasks.named("preBuild"){dependsOn(fonts)}
dependencies{implementation(platform("androidx.compose:compose-bom:2024.12.01"));implementation("androidx.compose.material3:material3");implementation("androidx.activity:activity-compose:1.9.3")}
