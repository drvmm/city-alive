plugins {
    java
    id("io.papermc.paperweight.userdev") version "2.0.0-beta.24"
}

group = "fr.drvm"
version = "1.2.0"

java {
    toolchain.languageVersion = JavaLanguageVersion.of(25)
}

repositories {
    mavenCentral()
    maven("https://raw.githubusercontent.com/Shopkeepers/Repository/main/releases/") {
        content { includeGroup("com.nisovin.shopkeepers") }
    }
    maven("https://repo.codemc.org/repository/maven-public/") {
        content { includeGroup("net.skinsrestorer") }
    }
    // Les autres plugins drvm : le jar de leur version publiée sur GitHub.
    exclusiveContent {
        forRepository {
            ivy("https://github.com/") {
                patternLayout { artifact("[organisation]/releases/download/v[revision]/[module]-[revision].[ext]") }
                metadataSources { artifact() }
            }
        }
        filter { includeGroupByRegex("drvmm/.*") }
    }
}

dependencies {
    paperweight.paperDevBundle("26.3.build.278-stable")
    // Ces plugins sont facultatifs : rien n'en est embarqué dans le jar.
    compileOnly("com.nisovin.shopkeepers:ShopkeepersAPI:2.28.1") { isTransitive = false }
    compileOnly("net.skinsrestorer:skinsrestorer-api:15.12.6") { isTransitive = false }
    compileOnly("drvmm/armor-plus:ArmorPlus:3.1.0")
    compileOnly("drvmm/shopkeeper-unifier:ShopkeeperUnifier:1.1.0")

    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks {
    compileJava {
        options.encoding = "UTF-8"
        options.compilerArgs.add("-Xlint:all,-processing,-classfile")
    }
    compileTestJava {
        options.encoding = "UTF-8"
    }
    test {
        useJUnitPlatform()
    }
    processResources {
        val props = mapOf("version" to project.version)
        inputs.properties(props)
        filesMatching("plugin.yml") { expand(props) }
    }
}
