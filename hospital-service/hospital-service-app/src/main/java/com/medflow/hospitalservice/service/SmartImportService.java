package com.medflow.hospitalservice.service;

import com.medflow.hospitalservice.dto.*;
import com.medflow.hospitalservice.entity.Hospital;
import org.springframework.web.multipart.MultipartFile;

public interface SmartImportService {
    SmartImportExtractResponse extractStructure(MultipartFile file, String floorName) throws Exception;

    ConfirmSmartImportResponse confirmImport(ConfirmSmartImportRequest request, Hospital hospital);
}
