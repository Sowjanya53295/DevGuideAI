package com.devguideai.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.devguideai.entity.Document;

public interface DocumentRepository extends JpaRepository<Document, Long> {

    List<Document> findAllByOwnerIdOrderByUploadedAtDesc(Long ownerId);

    Optional<Document> findByIdAndOwnerId(Long id, Long ownerId);
}