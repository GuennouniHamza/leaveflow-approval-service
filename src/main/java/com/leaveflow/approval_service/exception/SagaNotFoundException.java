package com.leaveflow.approval_service.exception;

public class SagaNotFoundException extends RuntimeException {

    public SagaNotFoundException(Long sagaId) {
        super("Saga introuvable : " + sagaId);
    }

    private SagaNotFoundException(String message) {
        super(message);
    }

    public static SagaNotFoundException parLeaveRequestId(Long leaveRequestId) {
        return new SagaNotFoundException("Aucune saga pour la demande de congé : " + leaveRequestId);
    }
}
