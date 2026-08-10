package com.jdk21.comment.result;

public class RetryableException extends RuntimeException {
    public RetryableException(String message) {
        super(message);
    }
}
