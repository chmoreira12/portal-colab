package com.portalcolab.request;

import com.portalcolab.request.domain.RequestRules;
import com.portalcolab.request.domain.RequestRules.VacationSelection;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RequestRulesTest {
    private final LocalDate today=LocalDate.of(2026,1,1);

    @Test void acceptsThirtyDaysAndComputesInclusiveEnd() {
        var periods=RequestRules.vacation(List.of(new VacationSelection(today.plusDays(1),30)),today);
        assertEquals(today.plusDays(30),periods.getFirst().getEndDate());
    }

    @Test void acceptsThreeNonOverlappingPeriodsAndSortsThem() {
        var periods=RequestRules.vacation(List.of(
            new VacationSelection(today.plusDays(40),10),
            new VacationSelection(today.plusDays(1),10),
            new VacationSelection(today.plusDays(20),10)),today);
        assertEquals(today.plusDays(1),periods.getFirst().getStartDate());
        assertEquals(3,periods.size());
    }

    @Test void rejectsOverlappingPeriods() {
        assertThrows(IllegalArgumentException.class,()->RequestRules.vacation(List.of(
            new VacationSelection(today.plusDays(1),20),
            new VacationSelection(today.plusDays(20),10)),today));
    }

    @Test void rejectsIncorrectTotalAndPastDates() {
        assertThrows(IllegalArgumentException.class,()->RequestRules.vacation(
            List.of(new VacationSelection(today.plusDays(1),15)),today));
        assertThrows(IllegalArgumentException.class,()->RequestRules.vacation(
            List.of(new VacationSelection(today,30)),today));
    }

    @Test void leaveRequiresValidDatesAndJustification() {
        assertEquals(1,RequestRules.leave(today,today,"Personal leave").size());
        assertThrows(IllegalArgumentException.class,()->RequestRules.leave(today,today.minusDays(1),"Reason"));
        assertThrows(IllegalArgumentException.class,()->RequestRules.leave(today,today," "));
    }
}
