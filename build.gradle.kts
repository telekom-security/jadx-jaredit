import java.util.Locale

plugins {
    id("java-library")

    id("com.gradleup.shadow") version "9.0.0-beta15"

    // auto update dependencies with 'useLatestVersions' task
    id("se.patrikerdes.use-latest-versions") version "0.2.18"
    id("com.github.ben-manes.versions") version "0.52.0"
}

repositories {
    mavenCentral()
}

dependencies {
    val jadxVersion = "1.5.2"
    val flatlafVersion = "3.6"

    testImplementation(platform("org.junit:junit-bom:5.13.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")

    compileOnly("io.github.skylot:jadx-core:$jadxVersion") {
        isChanging = jadxVersion.endsWith("-SNAPSHOT")
    }
    compileOnly("io.github.skylot:jadx-gui:$jadxVersion") {
        isChanging = jadxVersion.endsWith("-SNAPSHOT")
    }
    compileOnly("io.github.skylot:jadx-plugins-tools:$jadxVersion") {
        isChanging = jadxVersion.endsWith("-SNAPSHOT")
    }
    compileOnly("io.github.skylot:jadx-cli:$jadxVersion") {
        isChanging = jadxVersion.endsWith("-SNAPSHOT")
    }

    compileOnly("com.fifesoft:rsyntaxtextarea:3.6.0")
    compileOnly("com.formdev:flatlaf:$flatlafVersion")
    compileOnly("com.formdev:flatlaf-extras:$flatlafVersion")
    compileOnly("com.formdev:flatlaf-intellij-themes:$flatlafVersion")
    compileOnly("com.google.code.gson:gson:2.13.1")
    implementation("org.slf4j:slf4j-api:2.0.17")
}

java {
    sourceCompatibility = JavaVersion.VERSION_15
    targetCompatibility = JavaVersion.VERSION_15
}

version = System.getenv("VERSION") ?: "1.0.0"

tasks.test {
    useJUnitPlatform()
}

tasks.shadowJar {
    archiveClassifier.set("")
    exclude("META-INF/NOTICE")
    exclude("META-INF/LICENSE")
}

tasks.register("dist", Copy::class) {
    group = "jadx-jaredit"
    dependsOn(tasks.shadowJar)
    dependsOn(tasks.jar)
    from(tasks.shadowJar)
    into(layout.buildDirectory.dir("dist"))
}

tasks.dependencyUpdates {
    rejectVersionIf {
        // disallow release candidates as upgradable versions from stable versions
        isNonStable(candidate.version) && !isNonStable(currentVersion)
    }
}

fun isNonStable(version: String): Boolean {
    val stableKeyword = listOf("RELEASE", "FINAL", "GA").any { version.uppercase(Locale.getDefault()).contains(it) }
    val regex = "^[0-9,.v-]+(-r)?$".toRegex()
    val isStable = stableKeyword || regex.matches(version)
    return isStable.not()
}
