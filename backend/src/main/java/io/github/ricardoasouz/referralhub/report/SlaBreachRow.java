package io.github.ricardoasouz.referralhub.report;

import java.time.LocalDate;

/**
 * One line of the SLA breach report. It holds no patient data, so the file can be shared with service
 * managers; staff open the referral by its reference to see who it is.
 */
public record SlaBreachRow(
        String reference,
        String specialty,
        String priority,
        String status,
        LocalDate receivedOn,
        LocalDate dueOn,
        long daysOverdue) {

    static final String HEADER = "reference,specialty,priority,status,received_on,due_on,days_overdue";

    /** All fields are codes, dates or numbers, so no CSV quoting is needed. */
    String toCsvLine() {
        return String.join(",", reference, specialty, priority, status,
                receivedOn.toString(), dueOn.toString(), Long.toString(daysOverdue));
    }
}
