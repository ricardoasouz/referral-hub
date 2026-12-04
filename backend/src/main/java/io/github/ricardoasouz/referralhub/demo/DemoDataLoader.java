package io.github.ricardoasouz.referralhub.demo;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import io.github.ricardoasouz.referralhub.referral.Channel;
import io.github.ricardoasouz.referralhub.referral.NewReferral;
import io.github.ricardoasouz.referralhub.referral.Patient;
import io.github.ricardoasouz.referralhub.referral.Priority;
import io.github.ricardoasouz.referralhub.referral.Referral;
import io.github.ricardoasouz.referralhub.referral.ReferralRepository;
import io.github.ricardoasouz.referralhub.referral.ReferralStatus;
import io.github.ricardoasouz.referralhub.referral.Specialty;
import io.github.ricardoasouz.referralhub.referral.StatusChange;
import io.github.ricardoasouz.referralhub.referral.StatusChangeRepository;

/**
 * Loads a small, entirely fictional waiting list when the "demo" profile is active, including some
 * referrals already past their target so the worklist and the SLA report have something to show.
 * Names, identifiers and practices are invented.
 */
@Component
@Profile("demo")
public class DemoDataLoader implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataLoader.class);

    private static final List<Seed> SEEDS = List.of(
            new Seed("DEMO-0001", "Aoife Byrne", LocalDate.of(1984, 3, 12), "IHI-4821-7730", "Dr Sean Walsh", "GP0421",
                    Specialty.CARDIOLOGY, Priority.SOON,
                    "Exertional chest tightness for six weeks. Non-specific ST changes on resting ECG.", 3, null, null),
            new Seed("DEMO-0002", "Conor Walsh", LocalDate.of(1969, 11, 2), "IHI-1002-5521", "Dr Maeve Keane", "GP1187",
                    Specialty.ORTHOPAEDICS, Priority.ROUTINE,
                    "Progressive right knee pain limiting walking. X-ray shows moderate osteoarthritis.", 40,
                    Priority.ROUTINE, null),
            new Seed("DEMO-0003", "Siobhan Murphy", LocalDate.of(1992, 5, 30), "IHI-7713-0042", "Dr Patrick Daly",
                    "GP0763", Specialty.NEUROLOGY, Priority.URGENT,
                    "New severe headaches with visual disturbance over the last two weeks.", 18, null, null),
            new Seed("DEMO-0004", "Liam O'Brien", LocalDate.of(1958, 1, 17), "IHI-5530-9921", "Dr Sean Walsh", "GP0421",
                    Specialty.GASTROENTEROLOGY, Priority.SOON,
                    "Iron-deficiency anaemia with a change in bowel habit.", 65, Priority.URGENT, null),
            new Seed("DEMO-0005", "Niamh Kelly", LocalDate.of(1990, 7, 21), "IHI-3390-1184", "Dr Maeve Keane", "GP1187",
                    Specialty.DERMATOLOGY, Priority.SOON, "Changing pigmented lesion on the left forearm.", 10,
                    Priority.SOON, 12),
            new Seed("DEMO-0006", "Ciaran Doyle", LocalDate.of(1975, 9, 9), "IHI-2218-6605", "Dr Patrick Daly", "GP0763",
                    Specialty.RESPIRATORY, Priority.ROUTINE,
                    "Chronic cough for three months in a former smoker. Chest X-ray normal.", 25, null, null),
            new Seed("DEMO-0007", "Grace Ryan", LocalDate.of(2001, 12, 3), "IHI-8841-2290", "Dr Sean Walsh", "GP0421",
                    Specialty.ENDOCRINOLOGY, Priority.ROUTINE, "Raised TSH on two occasions, with fatigue.", 200,
                    null, null),
            new Seed("DEMO-0008", "Darragh Nolan", LocalDate.of(1983, 4, 25), "IHI-6602-7134", "Dr Maeve Keane",
                    "GP1187", Specialty.RHEUMATOLOGY, Priority.SOON,
                    "Symmetrical small-joint swelling and morning stiffness.", 30, Priority.SOON, null),
            new Seed("DEMO-0009", "Eimear Brennan", LocalDate.of(1964, 8, 14), "IHI-4410-3378", "Dr Patrick Daly",
                    "GP0763", Specialty.CARDIOLOGY, Priority.URGENT,
                    "Palpitations with near-syncope. Holter shows runs of SVT.", 6, Priority.URGENT, 4),
            new Seed("DEMO-0010", "Fionn McCarthy", LocalDate.of(1997, 2, 28), "IHI-9925-0817", "Dr Sean Walsh",
                    "GP0421", Specialty.ORTHOPAEDICS, Priority.ROUTINE,
                    "Recurrent shoulder dislocation after a sports injury.", 90, Priority.ROUTINE, null));

    private final ReferralRepository referrals;
    private final StatusChangeRepository statusChanges;
    private final Clock clock;

    public DemoDataLoader(ReferralRepository referrals, StatusChangeRepository statusChanges, Clock clock) {
        this.referrals = referrals;
        this.statusChanges = statusChanges;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (referrals.count() > 0) {
            log.info("Demo data not loaded: the database already has referrals");
            return;
        }
        ZoneId zone = clock.getZone();
        Instant now = clock.instant();
        for (Seed seed : SEEDS) {
            Instant receivedAt = now.minus(Duration.ofDays(seed.daysAgo()));
            Referral referral = referrals.save(Referral.receive(seed.toNewReferral(), Channel.JSON_API, receivedAt, zone));
            statusChanges.save(new StatusChange(referral.getId(), null, ReferralStatus.RECEIVED, receivedAt,
                    "intake:" + Channel.JSON_API.name(), null));

            if (seed.triagedAs() != null) {
                Instant triagedAt = receivedAt.plus(Duration.ofDays(2));
                referral.triage(seed.triagedAs(), zone, triagedAt);
                statusChanges.save(new StatusChange(referral.getId(), ReferralStatus.RECEIVED, ReferralStatus.TRIAGED,
                        triagedAt, "Dr Demo Consultant", "Triaged from demo data"));
            }
            if (seed.appointmentInDays() != null) {
                LocalDate appointment = LocalDate.now(clock).plusDays(seed.appointmentInDays());
                referral.schedule(appointment, now);
                statusChanges.save(new StatusChange(referral.getId(), ReferralStatus.TRIAGED, ReferralStatus.SCHEDULED,
                        now, "Dr Demo Consultant", "Appointment on " + appointment));
            }
        }
        log.info("Loaded {} demo referrals", SEEDS.size());
    }

    private record Seed(String messageId, String patientName, LocalDate dateOfBirth, String healthIdentifier,
                        String referrerName, String practiceCode, Specialty specialty, Priority requestedPriority,
                        String summary, int daysAgo, Priority triagedAs, Integer appointmentInDays) {

        NewReferral toNewReferral() {
            return new NewReferral(messageId, new Patient(patientName, dateOfBirth, healthIdentifier), referrerName,
                    practiceCode, specialty, requestedPriority, summary + " (Fictional demo data.)");
        }
    }
}
