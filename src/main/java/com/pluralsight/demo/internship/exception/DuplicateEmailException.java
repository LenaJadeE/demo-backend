package com.pluralsight.demo.internship.exception;

public class DuplicateEmailException extends RuntimeException {

    public DuplicateEmailException(String email) {
        super("A candidate with email " + email + " already exists");
    }
}
