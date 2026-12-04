package io.github.ricardoasouz.referralhub.report;

import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobExecutionException;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.stereotype.Service;

/** Starts the SLA breach report job. Spring Boot's default JobLauncher runs it synchronously. */
@Service
public class SlaReportService {

    private static final Logger log = LoggerFactory.getLogger(SlaReportService.class);

    private final JobLauncher jobLauncher;
    private final Job slaBreachReportJob;
    private final ReportStorage storage;
    private final Clock clock;

    public SlaReportService(JobLauncher jobLauncher, Job slaBreachReportJob, ReportStorage storage, Clock clock) {
        this.jobLauncher = jobLauncher;
        this.slaBreachReportJob = slaBreachReportJob;
        this.storage = storage;
        this.clock = clock;
    }

    public SlaReportResult run(LocalDate runDate) {
        storage.ensureDirectory();
        JobParameters parameters = new JobParametersBuilder()
                .addString("runDate", runDate.toString())
                // A new value each time, so the same date can be re-run after the data changes.
                .addLong("requestedAt", clock.millis())
                .toJobParameters();
        try {
            JobExecution execution = jobLauncher.run(slaBreachReportJob, parameters);
            long rows = execution.getStepExecutions().stream().mapToLong(StepExecution::getWriteCount).sum();
            log.info("SLA breach report for {} finished with status {} ({} rows)", runDate, execution.getStatus(), rows);
            if (execution.getStatus() != BatchStatus.COMPLETED) {
                throw new ReportFailedException("The SLA breach report for " + runDate + " ended with status "
                        + execution.getStatus() + ".");
            }
            return new SlaReportResult(runDate, execution.getStatus().name(), rows,
                    "/api/reports/sla-breaches/" + runDate);
        } catch (JobExecutionException e) {
            throw new ReportFailedException("The SLA breach report could not be started: " + e.getMessage());
        }
    }

    public Path reportFile(LocalDate runDate) {
        return storage.slaBreachFile(runDate);
    }
}
