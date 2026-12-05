package com.devguideai.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.devguideai.exception.DocumentStorageException;

@Service
public class DocumentStorageService {

    private final Path storageRoot;

    public DocumentStorageService(
            @Value("${app.storage.location}") String storageLocation) {

        try {
            this.storageRoot = Paths.get(storageLocation)
                    .toAbsolutePath()
                    .normalize();

            Files.createDirectories(this.storageRoot);
        } catch (IOException exception) {
            throw new DocumentStorageException(
                    "Document storage could not be initialized.",
                    exception
            );
        }
    }

    public String store(MultipartFile file) {

        String storedFilename = UUID.randomUUID().toString();
        Path destination = storageRoot.resolve(storedFilename).normalize();

        if (!destination.startsWith(storageRoot)) {
            throw new DocumentStorageException(
                    "Invalid storage destination."
            );
        }

        try (InputStream inputStream = file.getInputStream()) {
            Files.copy(
                    inputStream,
                    destination,
                    StandardCopyOption.REPLACE_EXISTING
            );

            return storedFilename;

        } catch (IOException exception) {
            throw new DocumentStorageException(
                    "The uploaded document could not be stored.",
                    exception
            );
        }
    }

    public Path load(String storedFilename) {

        Path file = storageRoot.resolve(storedFilename).normalize();

        if (!file.startsWith(storageRoot)) {
            throw new DocumentStorageException(
                    "Invalid document storage path."
            );
        }

        return file;
    }

    public void delete(String storedFilename) {

        try {
            Files.deleteIfExists(load(storedFilename));
        } catch (IOException exception) {
            throw new DocumentStorageException(
                    "The document file could not be deleted.",
                    exception
            );
        }
    }
}