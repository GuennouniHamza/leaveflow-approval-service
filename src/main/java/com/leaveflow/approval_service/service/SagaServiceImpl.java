package com.leaveflow.approval_service.service;

import java.util.Objects;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.leaveflow.approval_service.config.CurrentUser;
import com.leaveflow.approval_service.dto.DecisionRequest;
import com.leaveflow.approval_service.dto.SagaResponse;
import com.leaveflow.approval_service.entity.SagaInstance;
import com.leaveflow.approval_service.event.ApprovalDecisionEvent;
import com.leaveflow.approval_service.exception.InvalidSagaTransitionException;
import com.leaveflow.approval_service.exception.SagaNotFoundException;
import com.leaveflow.approval_service.repository.SagaInstanceRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class SagaServiceImpl implements SagaService {

    private final SagaInstanceRepository sagaInstanceRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final CurrentUser currentUser;

    /** Au-delà de ce nombre de jours (strictement), l'accord du manager ne suffit pas. */
    @Value("${saga.seuil-jours-rh:10}")
    private int seuilJoursRh;

    @Override
    public void traiterDecision(Long sagaId, DecisionRequest decision) {
        SagaInstance saga = sagaInstanceRepository.findById(sagaId)
                .orElseThrow(() -> new SagaNotFoundException(sagaId));

        switch (saga.getEtat()) {
            case EN_ATTENTE_MANAGER -> decisionManager(saga, decision);
            case EN_ATTENTE_RH -> decisionRh(saga, decision);
            default -> throw new InvalidSagaTransitionException(saga.getId(), saga.getEtat());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public SagaResponse trouverParLeaveRequestId(Long leaveRequestId) {
        return sagaInstanceRepository.findByLeaveRequestId(leaveRequestId)
                .map(SagaResponse::from)
                .orElseThrow(() -> SagaNotFoundException.parLeaveRequestId(leaveRequestId));
    }

    private void decisionManager(SagaInstance saga, DecisionRequest decision) {
        // Rôle vérifié AVANT employeeId() : un HR sans claim employee_id doit recevoir 403, pas 500.
        if (!currentUser.hasRole("MANAGER")) {
            throw new AccessDeniedException("Niveau 1 : rôle MANAGER requis");
        }
        if (!Objects.equals(currentUser.employeeId(), saga.getManagerId())) {
            throw new AccessDeniedException("Seul le manager de l'employé peut décider");
        }

        String commentaire = decision.commentaire();
        if (!decision.approuvee()) {
            terminer(saga, false, commentaire);
        } else if (saga.getNombreJours() > seuilJoursRh) {
            saga.escalader(commentaire); // passe en EN_ATTENTE_RH, rien n'est publié
        } else {
            terminer(saga, true, commentaire);
        }
    }

    private void decisionRh(SagaInstance saga, DecisionRequest decision) {
        if (!currentUser.hasRole("HR")) {
            throw new AccessDeniedException("Niveau 2 : rôle HR requis");
        }
        terminer(saga, decision.approuvee(), decision.commentaire());
    }

    /**
     * Unique point de sortie de la saga et unique appel Kafka (remplacé par l'outbox en 2.2).
     * saveAndFlush avant l'envoi : un conflit @Version échoue avant toute publication.
     */
    private void terminer(SagaInstance saga, boolean approuvee, String commentaire) {
        if (approuvee) {
            saga.approuver(commentaire);
        } else {
            saga.refuser(commentaire);
        }
        sagaInstanceRepository.saveAndFlush(saga);

        ApprovalDecisionEvent event = new ApprovalDecisionEvent(
                saga.getLeaveRequestId(), saga.getEmployeeId(), approuvee, commentaire);
        kafkaTemplate.send("approval-decisions", event);
    }
}
