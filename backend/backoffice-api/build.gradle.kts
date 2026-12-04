plugins {
    id("org.springframework.boot")
    id("io.spring.dependency-management")
    war
}

dependencies {
    implementation(project(":common"))
    implementation("org.flywaydb:flyway-core")
    implementation("org.flywaydb:flyway-database-postgresql")
    implementation("me.paulschwarz:spring-dotenv:4.0.0")
    implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:2.8.9")
    providedRuntime("org.springframework.boot:spring-boot-starter-tomcat")
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.security:spring-security-test")
    testRuntimeOnly("com.h2database:h2")
}

tasks.bootRun { workingDir = rootProject.projectDir }
tasks.war { enabled = false }
tasks.bootWar { archiveFileName.set("daily-riel.war") }
