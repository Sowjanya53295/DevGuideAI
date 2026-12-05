package com.devguideai.exception;

public class DocumentNotFoundException extends RuntimeException {

    public DocumentNotFoundException() {
        super("Document was not found.");
    }
}