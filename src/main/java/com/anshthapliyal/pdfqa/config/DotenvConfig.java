package com.anshthapliyal.pdfqa.config;

import io.github.cdimascio.dotenv.Dotenv;

public class DotenvConfig {
    public static void loadEnv() {
        // .env is optional: in Docker or CI the same values come from real environment variables
        Dotenv dotenv = Dotenv.configure().ignoreIfMissing().load();
        dotenv.entries().forEach(entry ->
            System.setProperty(entry.getKey(), entry.getValue())
        );
    }
}
