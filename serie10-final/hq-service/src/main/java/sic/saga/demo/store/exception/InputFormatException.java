package sic.saga.demo.store.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InputFormatException extends RuntimeException {
    public InputFormatException() {super();}
    public InputFormatException(String message) {super(message);}
    public InputFormatException(String message, Throwable cause) {super(message, cause);}
}
