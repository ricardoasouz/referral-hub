package io.github.ricardoasouz.referralhub.referral;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** The minimum patient data needed to book and match an appointment (data minimisation). */
@Embeddable
public class Patient {

    @Column(name = "patient_name", nullable = false, length = 120)
    private String name;

    @Column(name = "patient_date_of_birth", nullable = false)
    private LocalDate dateOfBirth;

    @Column(name = "patient_health_identifier", nullable = false, length = 32)
    private String healthIdentifier;

    protected Patient() {
        // for JPA
    }

    public Patient(String name, LocalDate dateOfBirth, String healthIdentifier) {
        this.name = name;
        this.dateOfBirth = dateOfBirth;
        this.healthIdentifier = healthIdentifier;
    }

    public String getName() {
        return name;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public String getHealthIdentifier() {
        return healthIdentifier;
    }
}
