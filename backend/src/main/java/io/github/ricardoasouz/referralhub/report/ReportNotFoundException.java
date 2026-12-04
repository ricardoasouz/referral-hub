package io.github.ricardoasouz.referralhub.report;

import java.time.LocalDate;

public class ReportNotFoundException extends RuntimeException {

    public ReportNotFoundException(LocalDate runDate) {
        super("No SLA breach report exists for " + runDate + ". Run the report for that date first.");
    }
}
