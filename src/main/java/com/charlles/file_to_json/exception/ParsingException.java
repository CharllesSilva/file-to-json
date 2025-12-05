package com.charlles.file_to_json.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class ParsingException extends RuntimeException {
    public ParsingException(String msg, Throwable cause) {
        super(msg, cause);
    }
    public ParsingException(String msg) {
        super(msg);
    }
}