package io.github.ricardoasouz.referralhub.report;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

import javax.sql.DataSource;

import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.database.JdbcCursorItemReader;
import org.springframework.batch.item.database.builder.JdbcCursorItemReaderBuilder;
import org.springframework.batch.item.file.FlatFileItemWriter;
import org.springframework.batch.item.file.builder.FlatFileItemWriterBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.FileSystemResource;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * Spring Batch job that lists open referrals past their waiting-time target into a CSV file.
 *
 * <p>Chunk-oriented: a cursor streams rows from PostgreSQL and the writer appends them 200 at a time,
 * so memory stays flat however long the waiting list gets. Job parameter {@code runDate} (yyyy-MM-dd)
 * makes the report reproducible for any past date.
 */
@Configuration(proxyBeanMethods = false)
public class SlaReportJobConfig {

    static final String JOB_NAME = "slaBreachReportJob";
    private static final int CHUNK_SIZE = 200;

    @Bean
    Job slaBreachReportJob(JobRepository jobRepository, Step slaBreachReportStep) {
        return new JobBuilder(JOB_NAME, jobRepository)
                .start(slaBreachReportStep)
                .build();
    }

    @Bean
    Step slaBreachReportStep(JobRepository jobRepository, PlatformTransactionManager transactionManager,
                             JdbcCursorItemReader<SlaBreachRow> slaBreachReader,
                             FlatFileItemWriter<SlaBreachRow> slaBreachWriter) {
        return new StepBuilder("slaBreachReportStep", jobRepository)
                .<SlaBreachRow, SlaBreachRow>chunk(CHUNK_SIZE, transactionManager)
                .reader(slaBreachReader)
                .writer(slaBreachWriter)
                .build();
    }

    /** Declared with the concrete type so the step-scoped proxy is opened and closed as an ItemStream. */
    @Bean
    @StepScope
    JdbcCursorItemReader<SlaBreachRow> slaBreachReader(DataSource dataSource, Clock clock,
                                                       @Value("#{jobParameters['runDate']}") String runDate) {
        LocalDate reportDate = LocalDate.parse(runDate);
        ZoneId zone = clock.getZone();
        return new JdbcCursorItemReaderBuilder<SlaBreachRow>()
                .name("slaBreachReader")
                .dataSource(dataSource)
                .sql("""
                        SELECT reference, specialty, COALESCE(triaged_priority, requested_priority) AS priority,
                               status, received_at, sla_due_date
                        FROM referral
                        WHERE status IN ('RECEIVED', 'TRIAGED') AND sla_due_date < ?
                        ORDER BY sla_due_date, received_at
                        """)
                .preparedStatementSetter(statement -> statement.setObject(1, reportDate))
                .rowMapper((rs, rowNum) -> {
                    LocalDate dueOn = rs.getObject("sla_due_date", LocalDate.class);
                    LocalDate receivedOn = rs.getObject("received_at", OffsetDateTime.class)
                            .atZoneSameInstant(zone)
                            .toLocalDate();
                    return new SlaBreachRow(
                            rs.getString("reference"),
                            rs.getString("specialty"),
                            rs.getString("priority"),
                            rs.getString("status"),
                            receivedOn,
                            dueOn,
                            ChronoUnit.DAYS.between(dueOn, reportDate));
                })
                .build();
    }

    @Bean
    @StepScope
    FlatFileItemWriter<SlaBreachRow> slaBreachWriter(ReportStorage storage,
                                                     @Value("#{jobParameters['runDate']}") String runDate) {
        return new FlatFileItemWriterBuilder<SlaBreachRow>()
                .name("slaBreachWriter")
                .resource(new FileSystemResource(storage.slaBreachFile(LocalDate.parse(runDate))))
                .encoding(StandardCharsets.UTF_8.name())
                .headerCallback(writer -> writer.write(SlaBreachRow.HEADER))
                .lineAggregator(SlaBreachRow::toCsvLine)
                .shouldDeleteIfExists(true)
                .build();
    }
}
