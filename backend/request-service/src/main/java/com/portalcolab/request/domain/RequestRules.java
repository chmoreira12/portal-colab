package com.portalcolab.request.domain;

import java.time.LocalDate;
import java.util.*;

public final class RequestRules {
    private static final Set<Integer> VACATION_LENGTHS=Set.of(10,15,20,30);
    private RequestRules() {}

    public record VacationSelection(LocalDate startDate, int days) {}

    public static List<RequestPeriod> vacation(List<VacationSelection> selections, LocalDate today) {
        if (selections==null || selections.isEmpty() || selections.size()>3)
            throw new IllegalArgumentException("Select one to three vacation periods");
        int total=0;
        var periods=new ArrayList<RequestPeriod>();
        for (var selection:selections) {
            if (selection==null || selection.startDate()==null || !selection.startDate().isAfter(today))
                throw new IllegalArgumentException("Vacation start must be in the future");
            if (!VACATION_LENGTHS.contains(selection.days()))
                throw new IllegalArgumentException("Invalid vacation duration");
            total+=selection.days();
            periods.add(new RequestPeriod(selection.startDate(),selection.startDate().plusDays(selection.days()-1L)));
        }
        if (total!=30) throw new IllegalArgumentException("Vacation periods must total 30 days");
        periods.sort(Comparator.comparing(RequestPeriod::getStartDate));
        for (int i=1;i<periods.size();i++) {
            if (!periods.get(i).getStartDate().isAfter(periods.get(i-1).getEndDate()))
                throw new IllegalArgumentException("Vacation periods overlap");
        }
        return List.copyOf(periods);
    }

    public static List<RequestPeriod> leave(LocalDate start, LocalDate end, String justification) {
        if (start==null || end==null || end.isBefore(start))
            throw new IllegalArgumentException("Invalid leave dates");
        if (justification==null || justification.isBlank() || justification.length()>500)
            throw new IllegalArgumentException("Leave justification required");
        return List.of(new RequestPeriod(start,end));
    }
}
