package io.github.ricardoasouz.referralhub.report;

import java.time.Clock;
import java.time.LocalDate;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Daily run of the SLA breach report. Set referralhub.reports.sla-cron to "-" to turn it off. */
@Component
public class SlaReportScheduler {

    private final SlaReportService service;
    private final Clock clock;

    public SlaReportScheduler(SlaReportService service, Clock clock) {
        this.service = service;
        this.clock = clock;
    }

    @Scheduled(cron = "${referralhub.reports.sla-cron:0 0 6 * * *}", zone = "${referralhub.time-zone:Europe/Dublin}")
    public void runDaily() {
        service.run(LocalDate.now(clock));
    }
}
