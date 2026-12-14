
plugins {
    java
}

group = "com.nsb"
version = "1.0.0"

repositories {
    mavenCentral()

    maven {
        url = uri("https://maven.leafmc.one/snapshots/")
    }
}

dependencies {
    compileOnly("cn.dreeam.leaf:leaf-api:26.3.local-SNAPSHOT")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

tasks.jar {
    archiveFileName.set("NSB-Damage.jar")
}
