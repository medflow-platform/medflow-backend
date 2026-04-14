package com.medflow.hospitalservice.dto;

import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StaffLoadConfigRequest {

    @Min(0)
    private int recommendedLoad;

    @Min(0)
    private int maxLoad;

    @com.fasterxml.jackson.annotation.JsonIgnore
    @jakarta.validation.constraints.AssertTrue(message = "Recommended load cannot exceed max load")
    public boolean isRangeValid() {
        return recommendedLoad <= maxLoad;
    }
}
