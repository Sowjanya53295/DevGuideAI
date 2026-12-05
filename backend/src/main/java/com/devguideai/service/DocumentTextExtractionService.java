package com.devguideai.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.devguideai.exception.InvalidDocumentException;

@Service
public class DocumentTextExtractionService {

    private final int maxExtractedCharacters;

    public DocumentTextExtractionService(
            @Value("${app.documents.max-extracted-characters:2000000}")
            int maxExtractedCharacters) {

        this.maxExtractedCharacters = maxExtractedCharacters;
    }

    public String extract(Path filePath, String filename) {

        String lowerFilename = filename.toLowerCase(Locale.ROOT);

        try {
            String extractedText;

            if (lowerFilename.endsWith(".pdf")) {
                extractedText = extractPdf(filePath);
            } else {
                extractedText = Files.readString(
                        filePath,
                        StandardCharsets.UTF_8
                );
            }

            String cleanedText = cleanText(extractedText);

            if (cleanedText.isBlank()) {
                throw new InvalidDocumentException(
                        "No extractable text was found. Scanned PDFs require OCR, which is not supported yet."
                );
            }

            if (cleanedText.length() > maxExtractedCharacters) {
                throw new InvalidDocumentException(
                        "Extracted document text exceeds the allowed character limit."
                );
            }

            return cleanedText;

        } catch (InvalidDocumentException exception) {
            throw exception;

        } catch (IOException exception) {
            throw new InvalidDocumentException(
                    "The document could not be read. Check that it is a valid PDF or UTF-8 text file."
            );
        }
    }

    private String extractPdf(Path filePath) throws IOException {

        try (PDDocument pdfDocument = Loader.loadPDF(filePath.toFile())) {

            PDFTextStripper stripper = new PDFTextStripper();

            stripper.setSortByPosition(true);

            return stripper.getText(pdfDocument);
        }
    }

    private String cleanText(String text) {

        if (text == null) {
            return "";
        }

        String cleaned = text
                .replace("\uFEFF", "")
                .replace("\r\n", "\n")
                .replace('\r', '\n');

        cleaned = cleaned.replaceAll(
                "[\\p{Cntrl}&&[^\\n\\t]]",
                ""
        );

        cleaned = cleaned.replaceAll("[\\t ]+", " ");
        cleaned = cleaned.replaceAll("\\n[ ]+", "\n");
        cleaned = cleaned.replaceAll("\\n{3,}", "\n\n");

        return cleaned.trim();
    }
}