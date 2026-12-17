package com.portalcolab.request.domain;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.Objects;

@Embeddable
public class RequestPeriod {
    @Column(name="start_date", nullable=false)
    private LocalDate startDate;
    @Column(name="end_date", nullable=false)
    private LocalDate endDate;

    protected RequestPeriod() {}
    public RequestPeriod(LocalDate startDate, LocalDate endDate) {
        this.startDate = Objects.requireNonNull(startDate);
        this.endDate = Objects.requireNonNull(endDate);
        if (endDate.isBefore(startDate)) throw new IllegalArgumentException("Invalid period");
    }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
}
