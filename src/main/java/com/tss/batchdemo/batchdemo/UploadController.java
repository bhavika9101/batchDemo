package com.tss.batchdemo.batchdemo;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api")
public class UploadController {

    @Autowired
    private FileProcessingService processingService;

    private static final List<String> REQUIRED_HEADERS = List.of("txId", "amount", "sender");

    @PostMapping
    public ResponseEntity<String> uploadBankFile(@RequestParam("file") MultipartFile file) {
        try {
            // 1. FAST HEADER VALIDATION
            BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream()));
            String headerLine = reader.readLine();

            if (headerLine == null || !validateHeaders(headerLine)) {
                return ResponseEntity.badRequest().body("Invalid CSV format: Missing columns.");
            }

            // 2. SAVE FILE TEMPORARILY
            Path tempFile = Files.createTempFile("upload-", ".csv");
            file.transferTo(tempFile);

            // 3. TRIGGER ASYNC PROCESSING
            processingService.processCsvAsynchronously(tempFile);

            // 4. RETURN 202 IMMEDIATELY
            return ResponseEntity.accepted().body("File accepted. Processing started in background.");

        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Error: " + e.getMessage());
        }
    }

    private boolean validateHeaders(String headerLine) {
        List<String> headers =  Arrays.asList(headerLine.split(","));
        return headers.containsAll(REQUIRED_HEADERS);
    }
}