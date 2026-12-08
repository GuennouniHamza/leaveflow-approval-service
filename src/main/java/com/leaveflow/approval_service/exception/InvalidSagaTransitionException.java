package com.leaveflow.approval_service.exception;

import com.leaveflow.approval_service.entity.EtatSaga;

public class InvalidSagaTransitionException extends RuntimeException {

    public InvalidSagaTransitionException(Long sagaId, EtatSaga etat) {
        super("Saga " + sagaId + " déjà dans l'état " + etat);
    }
}
