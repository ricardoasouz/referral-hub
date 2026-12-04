package io.github.ricardoasouz.referralhub.report;

import java.time.LocalDate;

/** Outcome of one report run, with the URL the CSV can be downloaded from. */
public record SlaReportResult(LocalDate runDate, String status, long rows, String downloadUrl) {
}
