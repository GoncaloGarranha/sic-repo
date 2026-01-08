package sic.saga.demo.order.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import sic.saga.demo.order.dto.ErrorResponseDTO;

/**
 * Global exception handler for sales-service
 * Returns consistent error responses using ErrorResponseDTO
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(InsufficientStockException.class)
    public ResponseEntity<ErrorResponseDTO> handleInsufficientStock(InsufficientStockException ex) {

        return ResponseEntity.status(HttpStatus.CONFLICT).body(
                buildErrorResponse(HttpStatus.CONFLICT, ex.getMessage())
        );
    }

    @ExceptionHandler(InvalidSaleRequestException.class)
    public ResponseEntity<ErrorResponseDTO> handleInvalidSaleRequest(InvalidSaleRequestException ex) {

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
                buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage())
        );
    }

    @ExceptionHandler(PaymentFailedException.class)
    public ResponseEntity<ErrorResponseDTO> handlePaymentFailed(PaymentFailedException ex) {

        ErrorResponseDTO error = buildErrorResponse(HttpStatus.PAYMENT_REQUIRED, ex.getMessage());

        if (ex.getTransactionId() != null) {
            error.addDetail("transactionId", ex.getTransactionId());
        }

        return ResponseEntity.status(HttpStatus.PAYMENT_REQUIRED).body(error);
    }

    @ExceptionHandler(StockReservationFailedException.class)
    public ResponseEntity<ErrorResponseDTO> handleStockReservationFailed(StockReservationFailedException ex) {

        ErrorResponseDTO error = buildErrorResponse(HttpStatus.CONFLICT, ex.getMessage());

        if (ex.getStoreCode() != null) {
            error.addDetail("storeCode", ex.getStoreCode());
        }

        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }

    @ExceptionHandler(SagaExecutionException.class)
    public ResponseEntity<ErrorResponseDTO> handleSagaExecution(SagaExecutionException ex) {

        ErrorResponseDTO error = buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage());

        if (ex.getCurrentState() != null) {
            error.addDetail("currentState", ex.getCurrentState());
        }

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
    }

    @ExceptionHandler(StockServiceUnavailableException.class)
    public ResponseEntity<ErrorResponseDTO> handleStockServiceUnavailable(StockServiceUnavailableException ex) {

        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(
                buildErrorResponse(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage())
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseDTO> handleGenericException(Exception ex) {

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage())
        );
    }

    private ErrorResponseDTO buildErrorResponse(HttpStatus status, String message) {
        return ErrorResponseDTO.builder()
                .status(status.value())
                .error(status.getReasonPhrase())
                .message(message);
    }
}

