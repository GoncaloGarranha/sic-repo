/*
MIT License

Copyright (c) 2025, Nuno Datia, ISEL

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
*/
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

