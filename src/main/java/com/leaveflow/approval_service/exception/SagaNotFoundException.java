package com.leaveflow.approval_service.exception;

public class SagaNotFoundException extends RuntimeException {

    public SagaNotFoundException(Long sagaId) {
        super("Saga introuvable : " + sagaId);
    }
}
