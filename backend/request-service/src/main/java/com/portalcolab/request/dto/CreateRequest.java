package com.portalcolab.request.dto;

import com.portalcolab.request.domain.RequestType;
import com.portalcolab.request.domain.RequestRules.VacationSelection;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

public record CreateRequest(@NotNull RequestType type,
    @Size(max=3) List<VacationSelection> vacationPeriods,
    LocalDate startDate, LocalDate endDate,
    @Size(max=500) String justification) {}
