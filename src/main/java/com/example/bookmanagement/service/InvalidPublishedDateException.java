package com.example.bookmanagement.service;

public class InvalidPublishedDateException extends RuntimeException {

    public InvalidPublishedDateException(String message) {
        super(message);
    }
}
