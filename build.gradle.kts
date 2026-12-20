plugins { java }
group = "id.vephilim"
version = "1.0.0-RC10.1"
repositories { maven("https://repo.extendedclip.com/content/repositories/placeholderapi/"); mavenCentral(); maven("https://repo.papermc.io/repository/maven-public/") }
dependencies {
    compileOnly("me.clip:placeholderapi:2.11.6")
    testImplementation("org.joml:joml:1.10.8")
    compileOnly("com.google.code.gson:gson:2.11.0")
    testImplementation("com.google.code.gson:gson:2.11.0")
    compileOnly("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT")
    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
java { toolchain { languageVersion.set(JavaLanguageVersion.of(21)) } }
tasks.test { useJUnitPlatform() }

tasks.processResources {
    inputs.property("version", project.version)
    filesMatching("plugin.yml") { expand("version" to project.version) }
}
tasks.jar { isPreserveFileTimestamps = false; isReproducibleFileOrder = true }

