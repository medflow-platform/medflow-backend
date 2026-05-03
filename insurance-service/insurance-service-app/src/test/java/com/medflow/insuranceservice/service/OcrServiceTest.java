package com.medflow.insuranceservice.service;

import com.medflow.insuranceservice.dto.OcrResultDto;
import com.medflow.insuranceservice.entity.Claim;
import com.medflow.insuranceservice.entity.enums.CareType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OcrServiceTest {

    @Mock
    private FileStorageService fileStorageService;

    @InjectMocks
    private OcrService ocrService;

    private Claim claim;

    @BeforeEach
    void setUp() {
        claim = Claim.builder()
                .id(1L)
                .amount(new BigDecimal("100.00"))
                .careType(CareType.GENERAL)
                .attachmentUrls(List.of("/uploads/invoice.pdf"))
                .build();
    }

    @Test
    void verifyDocumentsPhase_noAttachments_shouldReturnNotVerified() {
        claim.setAttachmentUrls(null);

        OcrResultDto result = ocrService.verifyDocumentsPhase(claim);

        assertFalse(result.isVerified());
        assertEquals(0.0, result.getConfidenceScore());
        assertTrue(result.getAnalysisNotes().contains("No attachments"));
    }

    @Test
    void verifyDocumentsPhase_validMatchingAmount_shouldReturnVerified() throws Exception {
        File mockPdf = createMockPdf("Medical invoice from Clinic. Total amount: 100.00 TND. Patient: John Doe. Doctor: Dr. Smith.");
        when(fileStorageService.loadFileAsResource(anyString())).thenReturn(new org.springframework.core.io.FileSystemResource(mockPdf));

        OcrResultDto result = ocrService.verifyDocumentsPhase(claim);

        assertTrue(result.isVerified());
        assertTrue(result.getConfidenceScore() > 0.7);
        assertTrue(result.getAnalysisNotes().contains("successful") || result.getAnalysisNotes().contains("tolerance"));

        mockPdf.delete();
    }

    @Test
    void verifyDocumentsPhase_mismatchAmount_shouldReturnNotVerified() throws Exception {
        File mockPdf = createMockPdf("Medical invoice from Clinic. Total amount: 85.00 TND. Patient: John Doe.");
        when(fileStorageService.loadFileAsResource(anyString())).thenReturn(new org.springframework.core.io.FileSystemResource(mockPdf));

        OcrResultDto result = ocrService.verifyDocumentsPhase(claim);

        assertFalse(result.isVerified());
        assertTrue(result.getAnalysisNotes().contains("mismatch"));

        mockPdf.delete();
    }

    @Test
    void verifyDocumentsPhase_noMedicalKeywords_shouldReturnNotVerified() throws Exception {
        File mockPdf = createMockPdf("This is just a random document with some numbers 100.00 and total.");
        when(fileStorageService.loadFileAsResource(anyString())).thenReturn(new org.springframework.core.io.FileSystemResource(mockPdf));

        OcrResultDto result = ocrService.verifyDocumentsPhase(claim);

        assertFalse(result.isVerified());
        assertTrue(result.getAnalysisNotes().contains("NOT a medical invoice"));

        mockPdf.delete();
    }

    @Test
    void analyzeDocumentPreview_validInvoice_shouldReturnVerified(@TempDir Path tempDir) throws Exception {
        File pdfFile = createMockPdfAt(tempDir, "Medical invoice from Hospital. Total amount: 150.00 TND. Doctor: Dr. Ahmed.");

        OcrResultDto result = ocrService.analyzeDocumentPreview(pdfFile, "/uploads/test.pdf");

        assertTrue(result.isVerified());
        assertNotNull(result.getExtractedAmount());
        assertEquals(0, new BigDecimal("150.00").compareTo(result.getExtractedAmount()));
        assertNotNull(result.getExtractedDoctorName());

        pdfFile.delete();
    }

    @Test
    void analyzeDocumentPreview_emptyPdf_shouldReturnNotVerified(@TempDir Path tempDir) throws Exception {
        File pdfFile = createMockPdfAt(tempDir, "");

        OcrResultDto result = ocrService.analyzeDocumentPreview(pdfFile, "/uploads/test.pdf");

        assertFalse(result.isVerified());
        assertEquals(0.25, result.getConfidenceScore());

        pdfFile.delete();
    }

    private File createMockPdf(String text) throws IOException {
        File temp = File.createTempFile("invoice", ".txt");
        try (FileWriter writer = new FileWriter(temp)) {
            writer.write(text);
        }
        return temp;
    }

    private File createMockPdfAt(Path dir, String text) throws IOException {
        File temp = dir.resolve("invoice.txt").toFile();
        try (FileWriter writer = new FileWriter(temp)) {
            writer.write(text);
        }
        return temp;
    }
}
