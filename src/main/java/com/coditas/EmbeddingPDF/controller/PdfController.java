package com.coditas.EmbeddingPDF.controller;

import com.coditas.EmbeddingPDF.service.PdfStorageService;
import org.springframework.ai.document.Document;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/pdf")
@CrossOrigin(origins = "http://localhost:5173")
public class PdfController {

    @Autowired
    private PdfStorageService pdfStorageService;

    @PostMapping("/upload")
    public ResponseEntity<String> uploadPdf(@RequestParam("file") MultipartFile file) {
        try {
            String extractedText = pdfStorageService.extractText(file);
            return ResponseEntity.ok("PDF uploaded and stored successfully.");
        } catch (IOException e) {
            return ResponseEntity.badRequest().body("Failed to process PDF: " + e.getMessage());
        }
    }

    @GetMapping("/ask")
    public String ask(
            @RequestParam String question,
            @RequestParam(required = false) String conversationId,
            @RequestParam(required = false, defaultValue = "false") boolean forceNewId
    ) {
        //Force a new conversation ID if requested
        if (forceNewId || conversationId == null || conversationId.isBlank()) {
            conversationId = UUID.randomUUID().toString();
        }

        String response = pdfStorageService.similaritySearchAnswer(question, conversationId);

        return "Conversation ID: " + conversationId + "\nResponse: " + response;
    }

//
//    @GetMapping("/allTexts")
//    public ResponseEntity<List<String>> getAllTexts() {
//        return ResponseEntity.ok(pdfStorageService.getAllTexts());
//    }
//
//    @GetMapping("/allEmbeds")
//    public ResponseEntity<List<float[]>> getAllEmbeds() {
//        return ResponseEntity.ok(pdfStorageService.getAllEmbeddings());
//    }
}
