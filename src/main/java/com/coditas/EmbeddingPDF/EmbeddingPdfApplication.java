package com.coditas.EmbeddingPDF;

import com.coditas.EmbeddingPDF.config.DotenvConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class EmbeddingPdfApplication {

	public static void main(String[] args) {
		DotenvConfig.loadEnv();
		SpringApplication.run(EmbeddingPdfApplication.class, args);
	}

}
