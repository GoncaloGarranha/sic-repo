package sic.saga.demo.store.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class HeadQuarterException extends RuntimeException {
    public HeadQuarterException() {
        super();
    }
    public HeadQuarterException(String message) {
        super(message);
    }
    public HeadQuarterException(String message, Throwable cause) {
        super(message, cause);
    }
}