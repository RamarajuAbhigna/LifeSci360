package com.lifesci360.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import com.fasterxml.jackson.annotation.JsonInclude;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class InvestigatorPerformanceDto {
    private String investigatorName;
    private long patientsCount;
    private long visitsCount;
    private long samplesCount;
}
