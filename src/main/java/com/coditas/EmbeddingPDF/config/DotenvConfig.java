package com.coditas.EmbeddingPDF.config;

import io.github.cdimascio.dotenv.Dotenv;

public class DotenvConfig {
    public static void loadEnv() {
        Dotenv dotenv = Dotenv.load();
        dotenv.entries().forEach(entry ->
            System.setProperty(entry.getKey(), entry.getValue())
        );
    }
}
