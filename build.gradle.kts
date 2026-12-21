
plugins {
    `java`
    `application`
}

repositories {
    mavenCentral()
}


// for versions see gradle/libs.version.toml
dependencies {
    implementation(libs.com.google.code.findbugs.jsr305)
    implementation(libs.com.google.code.gson.gson)
    implementation(libs.de.learnlib.distribution.learnlib.distribution)
    implementation(libs.org.seleniumhq.selenium.selenium.java)
    runtimeOnly(libs.ch.qos.logback.logback.classic)
}

group = "org.experiment.example.learnlib"
version = "1.0-SNAPSHOT"
description = "learning-project"


// --- Configure the Java Toolchain ---
java {
    toolchain {
        // This tells Gradle to use a JDK with a language version of 8
        languageVersion.set(JavaLanguageVersion.of(8))
    }
}


tasks.withType<JavaCompile>() {
    options.encoding = "UTF-8"
}

tasks.withType<Javadoc>() {
    options.encoding = "UTF-8"
}

// run main application from commandline with:  ./gradlew run
application {
    mainClass = "basiclearner.ExampleExperiment"
}

// src: https://stackoverflow.com/questions/13172137/console-application-with-java-and-gradle
//  By default, the system.in of your Gradle build is not wired up with the system.in of the run (JavaExec) task. 
//  You can enable this by adding the following:
tasks.named<JavaExec>("run") {
    standardInput = System.`in`
}

tasks.register<JavaExec>("runBBC") {
    group = "application"
    description = "Run the Synapse knocking black-box checking experiment"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("experiment.example.ExampleBBCExperiment")
}
