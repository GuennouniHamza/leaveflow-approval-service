package com.leaveflow.approval_service.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import lombok.extern.slf4j.Slf4j;

/**
 * Point unique de traduction des exceptions en réponses HTTP (ProblemDetail, RFC 9457).
 * Étend ResponseEntityExceptionHandler pour que les exceptions MVC standard
 * (paramètre manquant, type invalide, méthode non supportée...) gardent leur 4xx
 * au lieu d'être avalées par le handler générique 500.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(SagaNotFoundException.class)
    ProblemDetail sagaNotFound(SagaNotFoundException ex) {
        log.debug(ex.getMessage());
        return problem(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(InvalidSagaTransitionException.class)
    ProblemDetail invalidTransition(InvalidSagaTransitionException ex) {
        log.warn(ex.getMessage());
        return problem(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail dataIntegrity(DataIntegrityViolationException ex) {
        log.warn("Violation de contrainte", ex);
        return problem(HttpStatus.CONFLICT, "Conflit avec une donnée existante");
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ProblemDetail optimisticLock(ObjectOptimisticLockingFailureException ex) {
        log.warn("Modification concurrente : {}", ex.getMessage());
        return problem(HttpStatus.CONFLICT, "La saga a été modifiée en parallèle, réessayez");
    }

    @ExceptionHandler(AccessDeniedException.class)
    ProblemDetail accessDenied(AccessDeniedException ex) {
        log.debug("Accès refusé : {}", ex.getMessage());
        return problem(HttpStatus.FORBIDDEN, "Accès refusé");
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail unexpected(Exception ex) {
        log.error("Erreur inattendue", ex);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Erreur interne");
    }

    private ProblemDetail problem(HttpStatus status, String detail) {
        return ProblemDetail.forStatusAndDetail(status, detail);
    }
}
