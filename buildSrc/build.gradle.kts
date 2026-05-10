plugins {
    `kotlin-dsl`
}

repositories {
    maven(url = uri("https://jitpack.io"))
    mavenCentral()
    gradlePluginPortal()
}
dependencies {
    implementation(gradleApi())
    implementation(group = "com.github.savvasdalkitsis", name = "json-merge", version = "0.0.6")
    implementation(group = "org.json", name = "json", version = "20190722")
    implementation(group = "com.squareup.okhttp3", name = "okhttp", version = "4.2.2")
}

kotlinDslPluginOptions {
    experimentalWarning.set(false)
}
