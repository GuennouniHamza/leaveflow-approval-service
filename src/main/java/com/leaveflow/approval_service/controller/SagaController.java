package com.leaveflow.approval_service.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.leaveflow.approval_service.dto.DecisionRequest;
import com.leaveflow.approval_service.dto.SagaResponse;
import com.leaveflow.approval_service.service.SagaService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/sagas")
@RequiredArgsConstructor
public class SagaController {

    private final SagaService sagaService;

    @PostMapping("/{id}/decision")
    @PreAuthorize("hasAnyRole('MANAGER','HR')")
    public ResponseEntity<Void> decider(
            @PathVariable Long id,
            @Valid @RequestBody DecisionRequest decision) {
        sagaService.traiterDecision(id, decision);
        return ResponseEntity.ok().build();
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('MANAGER','HR','ADMIN')")
    public SagaResponse parDemande(@RequestParam Long leaveRequestId) {
        return sagaService.trouverParLeaveRequestId(leaveRequestId);
    }
}
