package com.medflow.hospitalservice.service;

import lombok.extern.slf4j.Slf4j;
import com.medflow.hospitalservice.dto.GlobalAssignmentAnalysisResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AssignmentAnalysisService {

    private final AssignmentExplanationService assignmentExplanationService;

    public GlobalAssignmentAnalysisResponse analyzeGlobal(UUID hospitalId) {
        log.info("Loading assignments from DB for hospital {}...", hospitalId);
        return assignmentExplanationService.analyzeGlobalAssignment(hospitalId);
    }
}
