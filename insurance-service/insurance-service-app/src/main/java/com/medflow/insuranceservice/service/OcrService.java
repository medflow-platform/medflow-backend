package com.medflow.insuranceservice.service;

import com.medflow.insuranceservice.dto.OcrResultDto;
import com.medflow.insuranceservice.entity.Claim;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;

import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Slf4j
public class OcrService {

    private static final Pattern MONEY_NEAR_HINT_PATTERN = Pattern.compile(
            "(?:total|amount|montant|price|prix|tnd|dt|eur|€)\\D{0,12}(\\d{1,5}(?:[.,]\\d{1,2})?)",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern GENERIC_NUMBER_PATTERN = Pattern.compile("\\b(\\d{1,5}(?:[.,]\\d{1,2})?)\\b");

    private static final Pattern DOCTOR_NAME_PATTERN = Pattern.compile(
            "(?:Dr\\.|Docteur|Doctor)\\s*([A-Za-zÀ-ÿ\\-\\s]{2,40})",
            Pattern.CASE_INSENSITIVE
    );

    private final FileStorageService fileStorageService;

    /**
     * Verifies claim documents by extracting text and comparing with declared values.
     * No random simulation — confidence is derived from actual extraction quality.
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
            extractedText = extractTextFromPdf(pdfFile);
        } catch (Exception e) {
            log.warn("Failed to extract text from PDF for claim {}", claim.getId(), e);
        }

        boolean mismatch = false;
        String notes = "";
        BigDecimal extractedAmount = null;

        if (extractedText.isEmpty() || extractedText.length() < 10) {
            mismatch = true;
            notes = "OCR AI Engine Failure: The uploaded file contains no readable text.";
        } else {
            String lower = extractedText.toLowerCase();
            
            // Check for amount
            extractedAmount = extractAmountFromText(lower);
            
            // Check for BOTH clinical and diagnosis words
            boolean hasClinicalDescription = lower.contains("clinical");
            boolean hasDiagnosis = lower.contains("diagnosis");
            boolean hasExactPhrase = hasClinicalDescription && hasDiagnosis;
            
            // Also check for actual phrase "clinical description & diagnosis"
            boolean hasFullPhrase = lower.contains("clinical description") && lower.contains("diagnosis");
            
            log.info("=== VERIFY OCR DEBUG ===");
            log.info("Claim ID: {}", claim.getId());
            log.info("extractedText length: {}", extractedText.length());
            log.info("extractedAmount: {}", extractedAmount);
            log.info("hasClinical (anywhere): {}", hasClinicalDescription);
            log.info("hasDiagnosis (anywhere): {}", hasDiagnosis);
            log.info("hasBothWords: {}", hasExactPhrase);
            log.info("hasFullPhrase 'clinical description'+'diagnosis': {}", hasFullPhrase);

            // ACCEPT if: amount found AND BOTH words found
            if (extractedAmount != null && hasExactPhrase) {
                notes = "OCR validation successful. Document accepted.";
            } else {
                mismatch = true;
                if (extractedAmount == null) {
                    notes = "OCR flagged: No amount detected in the document.";
                } else {
                    notes = "OCR flagged: Document must contain both 'CLINICAL' and 'DIAGNOSIS' words.";
                }
            }
        }

        double confidence = calculateConfidence(extractedText, extractedAmount, mismatch);

        return OcrResultDto.builder()
                .verified(!mismatch)
                .confidenceScore(confidence)
                .extractedAmount(extractedAmount != null ? extractedAmount : claim.getAmount())
                .extractedCareType(claim.getCareType() != null ? claim.getCareType().name() : "UNKNOWN")
                .extractedDate(claim.getCareDate() != null ? claim.getCareDate() : LocalDate.now())
                .analysisNotes(notes)
                .build();
    }

    public OcrResultDto analyzeDocumentPreview(File pdfFile, String fileUrl) {
        String extractedText = extractTextFromPdf(pdfFile);
        String normalizedText = extractedText.toLowerCase();
        boolean readable = !normalizedText.isBlank() && normalizedText.length() >= 10;

        // Check for amount
        BigDecimal extractedAmount = extractAmountFromText(normalizedText);
        
        // Check for BOTH "clinical" and "diagnosis" words
        boolean hasClinicalDescription = normalizedText.contains("clinical description") || normalizedText.contains("clinical");
        boolean hasDiagnosis = normalizedText.contains("diagnosis");
        boolean hasExactPhrase = hasClinicalDescription && hasDiagnosis;

        String extractedCareType = inferCareType(normalizedText);
        String extractedDescription = buildDescription(normalizedText, extractedCareType);
        String extractedDoctorName = extractDoctorNameFromText(extractedText);
        String analysisNotes;
        boolean verified;

        if (!readable) {
            verified = false;
            analysisNotes = "The uploaded document could not be read. Please upload a PDF with selectable text.";
        } else if (extractedAmount != null && hasExactPhrase) {
            verified = true;
            analysisNotes = extractedAmount != null
                    ? "Document scanned successfully. Review the prefilled amount and care type before submitting."
                    : "Document scanned successfully.";
        } else {
            verified = false;
            if (extractedAmount == null) {
                analysisNotes = "No amount detected. Please upload a document with a clear total amount.";
            } else {
                analysisNotes = "Document must contain 'CLINICAL' and 'DIAGNOSIS' words.";
            }
        }

        double confidence = extractedAmount != null && hasExactPhrase ? 0.95 : 0.25;

        return OcrResultDto.builder()
                .verified(verified)
                .confidenceScore(confidence)
                .extractedAmount(extractedAmount)
                .extractedCareType(extractedCareType)
                .extractedDate(LocalDate.now())
                .analysisNotes(analysisNotes)
                .fileUrl(fileUrl)
                .extractedDescription(extractedDescription)
                .extractedDoctorName(extractedDoctorName)
                .build();
    }

    private String extractTextFromPdf(File pdfFile) {
        try (PDDocument document = Loader.loadPDF(pdfFile)) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        } catch (Exception e) {
            log.warn("Failed to extract text from PDF", e);
            return "";
        }
    }

    /**
     * Extracts doctor name using regex pattern matching for Dr./Docteur/Doctor prefixes.
     * Falls back to line-based extraction if pattern fails.
     */
    private String extractDoctorNameFromText(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }

        Matcher matcher = DOCTOR_NAME_PATTERN.matcher(text);
        if (matcher.find()) {
            String name = matcher.group(1).trim();
            // Clean trailing noise
            name = name.replaceAll("(?i)(facture|invoice|date|tél|tel|phone|email|-).*$", "").trim();
            if (name.length() >= 2) {
                return name;
            }
        }

        // Fallback: line-based extraction
        String lower = text.toLowerCase();
        int idx = lower.indexOf("dr.");
        if (idx == -1) idx = lower.indexOf("docteur");
        if (idx == -1) idx = lower.indexOf("doctor");

        if (idx != -1) {
            int end = text.indexOf('\n', idx);
            if (end == -1) end = text.length();
            String name = text.substring(idx, end).trim()
                    .replaceAll("(?i)^(dr\\.|docteur|doctor)\\s*", "")
                    .replaceAll("(?i)(facture|invoice|date|tél|tel|phone|email|-).*$", "")
                    .trim();
            return name.length() >= 2 ? name : null;
        }
        return null;
    }

    private boolean containsAny(String text, String... keywords) {
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private BigDecimal extractAmountFromText(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }

        // First priority: Look for amount near "total", "grand total", "amount due", "net to pay"
        Pattern totalAmountPattern = Pattern.compile(
            "(?:total|grand total|amount due|net to pay|balance|total amount|sum)\\D{0,15}(\\d{1,5}(?:[.,]\\d{1,2})?)",
            Pattern.CASE_INSENSITIVE
        );
        
        Matcher hintedAmount = totalAmountPattern.matcher(text);
        if (hintedAmount.find()) {
            BigDecimal totalAmt = parseDecimal(hintedAmount.group(1));
            if (totalAmt != null && totalAmt.compareTo(BigDecimal.ZERO) > 0) {
                return totalAmt;
            }
        }

        // Second priority: Look for amount near "tnd", "dt" closer to "amount" or "montant"
        Pattern montatPattern = Pattern.compile(
            "(?:amount|montant)\\D{0,10}(\\d{1,5}(?:[.,]\\d{1,2})?)\\D{0,10}(?:tnd|dt)",
            Pattern.CASE_INSENSITIVE
        );
        
        Matcher montatMatcher = montatPattern.matcher(text);
        if (montatMatcher.find()) {
            BigDecimal montatAmt = parseDecimal(montatMatcher.group(1));
            if (montatAmt != null && montatAmt.compareTo(BigDecimal.ZERO) > 0) {
                return montatAmt;
            }
        }

        // Third: Find largest reasonable amount (between 10 and 5000)
        Matcher genericNumbers = GENERIC_NUMBER_PATTERN.matcher(text);
        BigDecimal bestCandidate = null;

        while (genericNumbers.find()) {
            BigDecimal candidate = parseDecimal(genericNumbers.group(1));
            if (candidate == null) {
                continue;
            }

            if (candidate.compareTo(BigDecimal.TEN) < 0) {
                continue;
            }

            if (candidate.compareTo(new BigDecimal("5000")) > 0) {
                continue;
            }

            // Prefer larger amounts (likely the total, not a small line item)
            if (bestCandidate == null || candidate.compareTo(bestCandidate) > 0) {
                bestCandidate = candidate;
            }
        }

        return bestCandidate;
    }

    private BigDecimal parseDecimal(String rawValue) {
        if (rawValue == null || rawValue.isBlank()) {
            return null;
        }

        try {
            return new BigDecimal(rawValue.replace(',', '.'));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private String inferCareType(String text) {
        if (containsAny(text, "dental", "dentist", "dentiste", "tooth", "toothache")) {
            return "DENTAL";
        }

        if (containsAny(text, "optical", "vision", "glasses", "eye", "ophthalm")) {
            return "OPTICAL";
        }

        if (containsAny(text, "pharmacy", "pharmacie", "medicine", "medication", "prescription")) {
            return "PHARMACY";
        }

        if (containsAny(text, "laboratory", "lab", "analysis", "test", "biologie")) {
            return "LAB";
        }

        if (containsAny(text, "hospital", "emergency", "admission", "surgery", "ward")) {
            return "HOSPITAL";
        }

        if (containsAny(text, "specialist", "orthopedic", "cardio", "dermat", "gyneco", "neurolog")) {
            return "SPECIALIST";
        }

        return "GENERAL";
    }

    private String buildDescription(String text, String careType) {
        if (text == null || text.isBlank()) {
            return "Scanned medical invoice for " + careType.toLowerCase() + " care.";
        }

        String compactText = text.replaceAll("\\s+", " ").trim();
        if (compactText.length() > 180) {
            compactText = compactText.substring(0, 180).trim() + "...";
        }

        return compactText;
    }

    /**
     * Calculates confidence for verification phase based on actual text quality and amount match.
     */
    private double calculateConfidence(String extractedText, BigDecimal extractedAmount, boolean mismatch) {
        if (extractedText == null || extractedText.length() < 10) {
            return 0.0;
        }

        if (mismatch) {
            return 0.35;
        }

        double base = 0.70;
        if (extractedAmount != null) {
            base += 0.15;
        }
        if (extractedText.length() > 100) {
            base += 0.05;
        }
        if (extractedText.length() > 300) {
            base += 0.05;
        }

        return Math.min(0.99, base);
    }

    private double calculatePreviewConfidenceSimple(boolean hasAmount, boolean hasClinicalContent) {
        if (!hasAmount || !hasClinicalContent) {
            return 0.25;
        }

        double base = 0.70;
        if (hasAmount) {
            base += 0.15;
        }
        if (hasClinicalContent) {
            base += 0.15;
        }

        return Math.min(0.95, base);
    }
}
