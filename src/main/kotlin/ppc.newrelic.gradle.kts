// El agente de Java de New Relic para un servicio. Va aparte de ppc.kotlin-service
// porque es observabilidad y no cómo se compila: un servicio lo suma si manda datos.
//
// El agente no es una dependencia de la app y no va al classpath: se baja en una
// configuración aparte y se copia a build/newrelic/newrelic.jar, de donde lo toma el
// Dockerfile. Se engancha a la JVM con -javaagent antes de que arranque Spring.
plugins {
    // Trae Spring Boot, que crea la tarea bootJar de la que se cuelga la copia
    id("ppc.kotlin-service")
}

// La versión probada en infraestructura#46 con Spring Boot 4.1.1 y Java 21.
// Vive acá y solo acá: los servicios no la repiten.
val newRelicVersion = "9.5.0"

val newRelicAgent = configurations.create("newRelicAgent")

dependencies {
    newRelicAgent("com.newrelic.agent.java:newrelic-agent:$newRelicVersion")
    // Esta sí va al classpath, solo para leer el trace id. Sin el agente devuelve vacío,
    // así que la app corre igual en local y en los tests.
    implementation("com.newrelic.agent.java:newrelic-api:$newRelicVersion")
}

val copyNewRelicAgent =
    tasks.register<Copy>("copyNewRelicAgent") {
        description = "Deja el jar del agente en build/newrelic/newrelic.jar para el Dockerfile"
        from(newRelicAgent)
        into(layout.buildDirectory.dir("newrelic"))
        rename { "newrelic.jar" }
    }

// Colgado de bootJar y no invocado aparte desde el Dockerfile: así el jar aparece
// siempre que se arme el artefacto, lo arme quien lo arme
tasks.named("bootJar") {
    dependsOn(copyNewRelicAgent)
}
