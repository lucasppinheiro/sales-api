package com.lucas.salesapi.exception;

/** A operação é válida, mas o estado atual do recurso não a permite. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
