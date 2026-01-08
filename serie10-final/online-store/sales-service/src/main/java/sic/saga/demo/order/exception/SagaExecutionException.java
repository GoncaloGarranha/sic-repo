package sic.saga.demo.order.exception;

public class SagaExecutionException extends RuntimeException {

    private final String sagaId;
    private final String currentState;

    public SagaExecutionException(String message, String sagaId, String currentState) {
        super(message);
        this.sagaId = sagaId;
        this.currentState = currentState;
    }

    public SagaExecutionException(String message, String sagaId) {
        super(message);
        this.sagaId = sagaId;
        this.currentState = null;
    }

    public String getSagaId() {
        return sagaId;
    }

    public String getCurrentState() {
        return currentState;
    }
}

