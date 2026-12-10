package com.leaveflow.approval_service.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Corps de POST /api/sagas/{id}/decision. 500 = longueur des colonnes commentaire en V1. */
public record DecisionRequest(
        @NotNull Boolean approuvee,
        @Size(max = 500) String commentaire) {
}
