plugins {
	java
	id("org.springframework.boot") version "4.1.1"
	id("io.spring.dependency-management") version "1.1.7"
}

group = "sbsd.webshop"
version = "0.0.1-SNAPSHOT"

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(21)
	}
}

// Spring Cloud's release train has to be pinned separately from Spring Boot's
// own version — this is the train compatible with Spring Boot 4.x.
val springCloudVersion = "2025.1.0"

dependencyManagement {
	imports {
		mavenBom("org.springframework.cloud:spring-cloud-dependencies:$springCloudVersion")
	}
}

dependencies {
	// The gateway is almost nothing but this one starter. It brings Spring
	// Cloud Gateway (reactive, on Netty) — no web MVC, no database, no JPA.
	// Routing is all it does, and it is configured in application.yml, not Java.
	implementation("org.springframework.cloud:spring-cloud-starter-gateway-server-webflux")
	implementation("org.springframework.boot:spring-boot-starter-actuator")
	testImplementation("org.springframework.boot:spring-boot-starter-test")
}

tasks.withType<Test> {
	useJUnitPlatform()
}
