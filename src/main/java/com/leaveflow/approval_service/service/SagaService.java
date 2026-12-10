package com.leaveflow.approval_service.service;

import com.leaveflow.approval_service.dto.DecisionRequest;
import com.leaveflow.approval_service.dto.SagaResponse;

public interface SagaService {
	void traiterDecision(Long sagaId, DecisionRequest decision);

	SagaResponse trouverParLeaveRequestId(Long leaveRequestId);
}
