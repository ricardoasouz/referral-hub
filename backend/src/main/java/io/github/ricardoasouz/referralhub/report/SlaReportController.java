package io.github.ricardoasouz.referralhub.report;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports/sla-breaches")
public class SlaReportController {

    private static final MediaType TEXT_CSV = new MediaType("text", "csv", StandardCharsets.UTF_8);

    private final SlaReportService service;
    private final Clock clock;

    public SlaReportController(SlaReportService service, Clock clock) {
        this.service = service;
        this.clock = clock;
    }

    /** Runs the report for {@code date} (default: today) and returns where to download it. */
    @PostMapping
    public SlaReportResult run(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                               LocalDate date) {
        return service.run(date != null ? date : LocalDate.now(clock));
    }

    @GetMapping("/{date}")
    public ResponseEntity<Resource> download(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                                             LocalDate date) {
        Path file = service.reportFile(date);
        if (!Files.isRegularFile(file)) {
            throw new ReportNotFoundException(date);
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(file.getFileName().toString()).build().toString())
                .contentType(TEXT_CSV)
                .body(new FileSystemResource(file));
    }
}
