package sic.saga.demo.order.exception;

public class SagaExecutionException extends RuntimeException {

    private final Long sagaId;
    private final String currentState;

    public SagaExecutionException(String message, Long sagaId, String currentState) {
        super(message);
        this.sagaId = sagaId;
        this.currentState = currentState;
    }

    public SagaExecutionException(String message, Long sagaId) {
        super(message);
        this.sagaId = sagaId;
        this.currentState = null;
    }

    public Long getSagaId() {
        return sagaId;
    }

    public String getCurrentState() {
        return currentState;
    }
}

