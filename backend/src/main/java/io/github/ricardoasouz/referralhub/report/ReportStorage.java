package io.github.ricardoasouz.referralhub.report;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import org.springframework.stereotype.Component;

import io.github.ricardoasouz.referralhub.config.ReferralHubProperties;

/** Where report files live. File names are built from a parsed date, so a request cannot escape the folder. */
@Component
public class ReportStorage {

    private final Path directory;

    public ReportStorage(ReferralHubProperties properties) {
        this.directory = Path.of(properties.reports().dir()).toAbsolutePath().normalize();
    }

    public Path slaBreachFile(LocalDate runDate) {
        return directory.resolve("sla-breaches-" + runDate + ".csv");
    }

    public void ensureDirectory() {
        try {
            Files.createDirectories(directory);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot create report directory " + directory, e);
        }
    }
}
