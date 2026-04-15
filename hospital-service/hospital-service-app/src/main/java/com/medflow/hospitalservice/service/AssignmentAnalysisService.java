package com.medflow.hospitalservice.service;

import com.medflow.hospitalservice.dto.GlobalAssignmentAnalysisResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AssignmentAnalysisService {

    private final AssignmentExplanationService assignmentExplanationService;

    public GlobalAssignmentAnalysisResponse analyzeGlobal(UUID hospitalId) {
        return assignmentExplanationService.analyzeGlobalAssignment(hospitalId);
    }
}
