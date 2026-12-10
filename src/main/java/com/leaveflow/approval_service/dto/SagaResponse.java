package com.leaveflow.approval_service.dto;

import java.time.LocalDateTime;

import com.leaveflow.approval_service.entity.EtatSaga;
import com.leaveflow.approval_service.entity.SagaInstance;

/** Vue en lecture d'une saga : n'expose pas l'entité JPA. */
public record SagaResponse(
        Long id,
        Long leaveRequestId,
        Long employeeId,
        Long managerId,
        EtatSaga etat,
        Integer nombreJours,
        String commentaireManager,
        String commentaireRh,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static SagaResponse from(SagaInstance saga) {
        return new SagaResponse(
                saga.getId(),
                saga.getLeaveRequestId(),
                saga.getEmployeeId(),
                saga.getManagerId(),
                saga.getEtat(),
                saga.getNombreJours(),
                saga.getCommentaireManager(),
                saga.getCommentaireRh(),
                saga.getCreatedAt(),
                saga.getUpdatedAt());
    }
}
