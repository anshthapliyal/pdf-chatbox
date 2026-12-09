package com.anshthapliyal.pdfqa;

import com.anshthapliyal.pdfqa.config.DotenvConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class EmbeddingPdfApplication {

	public static void main(String[] args) {
		DotenvConfig.loadEnv();
		SpringApplication.run(EmbeddingPdfApplication.class, args);
	}

}
