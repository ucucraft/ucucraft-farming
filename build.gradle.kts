plugins {
    java
    id("xyz.jpenilla.run-paper") version "2.3.1"
}

group = "net.ucucraft"
version = "0.9.0"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

fun sibling(dir: String, module: String, jar: String) =
    if (file("../$dir").isDirectory) module else files("libs/$jar")

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.4.1.build.90-beta")
    compileOnly(sibling("ucucraft-items", "net.ucucraft:ucucraft-items:0.9.0", "ucucraft-items-0.9.0.jar"))
    compileOnly(sibling("ucucraft-weather", "net.ucucraft:ucucraft-weather:0.9.0", "ucucraft-weather-0.9.0.jar"))
    compileOnly(sibling("ucucraft-natural-resources", "net.ucucraft:ucucraft-natural-resources:0.9.0", "ucucraft-natural-resources-0.9.0.jar"))
    testImplementation("io.papermc.paper:paper-api:26.4.1.build.90-beta")
    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

tasks {
    compileJava {
        options.encoding = "UTF-8"
        options.release.set(25)
    }
    processResources {
        filteringCharset = "UTF-8"
        val props = mapOf("version" to project.version)
        inputs.properties(props)
        filesMatching("plugin.yml") {
            expand(props)
        }
    }
    test {
        useJUnitPlatform()
        maxHeapSize = "1G"
    }
    runServer {
        minecraftVersion("26.4.1")
    }
}
