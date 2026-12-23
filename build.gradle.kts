plugins { java }
group = "id.vephilim"
version = "2.0.0-RC2"
repositories {
    maven("https://repo.hibiscusmc.com/releases/") { content { includeGroup("com.hibiscusmc") } }
    mavenCentral()
    maven("https://api.modrinth.com/maven") { content { includeGroup("maven.modrinth") } }
    maven("https://repo.papermc.io/repository/maven-public/")
}
dependencies {
    compileOnly("com.hibiscusmc:HMCCosmetics:2.9.1") { isTransitive = false }
    compileOnly("maven.modrinth:placeholderapi:2.11.6")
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


// Keep the legacy sources for regression tests, never load or ship their renderer.
tasks.jar {
    include("plugin.yml", "addon.yml", "menus/main.yml")
    listOf("HmcAddon","HmcRig","HmcMotion","HmcMenu","HmcShop","ShopRules","VaultHook","ItemsAdderHook",
        "PurchaseJournal","PlayerDataStore","CosmeticRegistry").forEach {
        include("id/vephilim/cosmetic/$it*.class")
    }
}
