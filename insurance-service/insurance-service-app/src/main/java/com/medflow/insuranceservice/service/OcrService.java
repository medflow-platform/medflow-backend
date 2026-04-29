package com.medflow.insuranceservice.service;

import com.medflow.insuranceservice.dto.OcrResultDto;
import com.medflow.insuranceservice.entity.Claim;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Random;

@Service
@RequiredArgsConstructor
@Slf4j
public class OcrService {

    private final Random random = new Random();
    private final FileStorageService fileStorageService;

    /**
     * Mocks an OCR extraction on the doctor's attachments.
     * In a real architecture, this would send the document to AWS Textract or Gemini API.
     */
    public OcrResultDto verifyDocumentsPhase(Claim claim) {
        if (claim.getAttachmentUrls() == null || claim.getAttachmentUrls().isEmpty()) {
            return OcrResultDto.builder()
                    .verified(false)
                    .confidenceScore(0.0)
                    .analysisNotes("Cannot run OCR: No attachments found on this claim.")
                    .build();
        }

        String firstUrl = claim.getAttachmentUrls().get(0);
        String fileName = firstUrl.substring(firstUrl.lastIndexOf('/') + 1);
        String extractedText = "";

        try {
            File pdfFile = fileStorageService.loadFileAsResource(fileName).getFile();
            try (PDDocument document = Loader.loadPDF(pdfFile)) {
                PDFTextStripper stripper = new PDFTextStripper();
                extractedText = stripper.getText(document).toLowerCase();
            }
        } catch (Exception e) {
            log.warn("Failed to extract text from PDF", e);
        }

        boolean mismatchSimulated = false;
        String notes = "";
        BigDecimal extractedAmount = claim.getAmount();

        // Intelligent OCR heuristic: Check if it's even an invoice/medical document!
        if (extractedText.isEmpty() || extractedText.length() < 10) {
            mismatchSimulated = true;
            notes = "OCR AI Engine Failure: The uploaded file contains no readable text. Scanned images without text layers or blank documents are not accepted.";
        } else {
            // Require the document to contain AT LEAST ONE clear medical or invoice keyword.
            boolean hasMedicalKeyword = extractedText.contains("clinic") || extractedText.contains("hospital") || 
                                        extractedText.contains("doctor") || extractedText.contains("docteur") || 
                                        extractedText.contains("patient") || extractedText.contains("medical") ||
                                        extractedText.contains("consultation");
            
            boolean hasFinancialKeyword = extractedText.contains("factur") || extractedText.contains("invoice") || 
                                          extractedText.contains("tnd") || extractedText.contains("montant") || 
                                          extractedText.contains("amount") || extractedText.contains("total");

            if (!hasMedicalKeyword || !hasFinancialKeyword) {
                mismatchSimulated = true;
                notes = "OCR AI flagged document: The uploaded PDF is clearly NOT a medical invoice. It must contain BOTH clear medical and financial terminology.";
            }
        }
        
        if (notes.isEmpty()) {
            // Simulate rare validation failure for demonstration (10% chance)
            mismatchSimulated = random.nextInt(10) == 0;
            extractedAmount = mismatchSimulated 
                    ? claim.getAmount().subtract(new BigDecimal("15.00")) // OCR reads a different amount
                    : claim.getAmount();

            notes = mismatchSimulated 
                    ? "OCR mismatch. Invoice amount appears to be " + extractedAmount + " TND instead of " + claim.getAmount() + " TND."
                    : "OCR validation successful. The uploaded invoice perfectly matches the declared claim amount.";
        }

        double confidence = mismatchSimulated ? 0.35 + (random.nextDouble() * 0.2) : 0.95 + (random.nextDouble() * 0.04);

        return OcrResultDto.builder()
                .verified(!mismatchSimulated)
                .confidenceScore(confidence)
                .extractedAmount(extractedAmount)
                .extractedCareType(claim.getCareType() != null ? claim.getCareType().name() : "UNKNOWN")
                .extractedDate(claim.getCareDate() != null ? claim.getCareDate() : LocalDate.now())
                .analysisNotes(notes)
                .build();
    }
}
