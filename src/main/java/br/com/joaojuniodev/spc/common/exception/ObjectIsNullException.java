package br.com.joaojuniodev.spc.common.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class ObjectIsNullException extends RuntimeException {
    public ObjectIsNullException() {}

    public ObjectIsNullException(String message) {
        super(message);
    }
}
