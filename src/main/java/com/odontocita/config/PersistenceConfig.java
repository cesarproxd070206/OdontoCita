package com.odontocita.config;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import java.util.Map;

public final class PersistenceConfig {

    private PersistenceConfig() {
    }

    public static EntityManagerFactory createEntityManagerFactory() {
        return Persistence.createEntityManagerFactory("odontocita", Map.of(
                "jakarta.persistence.jdbc.user", requiredEnvironmentVariable("ODONTOCITA_DB_USER"),
                "jakarta.persistence.jdbc.password", requiredEnvironmentVariable("ODONTOCITA_DB_PASSWORD")
        ));
    }

    private static String requiredEnvironmentVariable(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Variable de entorno requerida: " + name);
        }
        return value;
    }
}
