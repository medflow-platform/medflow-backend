package com.medflow.stockservice.controller;

import com.medflow.stockservice.service.AiService;
import com.medflow.stockservice.service.OcrService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/scan")
@RequiredArgsConstructor
@CrossOrigin("*")
public class ScanController {

    private final OcrService ocrService;
    private final AiService aiService;

    // 📸 OCR simple
    @PostMapping("/ocr")
    public String scan(@RequestBody Map<String, String> body) {

        String image = body.get("image");

        return ocrService.extractText(image);
    }

    // 🧠 OCR + AI
    @PostMapping("/scan-and-explain")
    public String scanAndExplain(@RequestBody Map<String, String> body) {

        String image = body.get("image");

        // 1. OCR
        String text = ocrService.extractText(image);

        // 2. Prompt AI
        String prompt = """
You are a professional pharmacist.

From this text, extract and explain:

- Drug name
- Dosage
- Usage
- Warnings

Return clean formatted output.

Text:
""" + text;

        // 3. AI
        return aiService.askAI(prompt);
    }
}
