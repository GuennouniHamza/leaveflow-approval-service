package com.leaveflow.approval_service.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.leaveflow.approval_service.service.SagaService;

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
            @RequestParam boolean approuvee,
            @RequestParam(required = false) String commentaire) {
        sagaService.traiterDecision(id, approuvee, commentaire);
        return ResponseEntity.ok().build();
    }
}