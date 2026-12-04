package io.github.ricardoasouz.referralhub.referral.xml;

import java.time.LocalDate;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;

import io.github.ricardoasouz.referralhub.referral.Priority;
import io.github.ricardoasouz.referralhub.referral.Specialty;
import io.github.ricardoasouz.referralhub.referral.api.CreateReferralRequest;

/** JAXB view of the {@code <referral>} root element. Only built after the message passed the XSD. */
@XmlRootElement(name = "referral")
@XmlAccessorType(XmlAccessType.FIELD)
public class XmlReferral {

    @XmlAttribute(name = "messageId", required = true)
    private String messageId;

    @XmlElement(required = true)
    private XmlPatient patient;

    @XmlElement(required = true)
    private XmlReferrer referrer;

    @XmlElement(required = true)
    private String specialty;

    @XmlElement(required = true)
    private String requestedPriority;

    @XmlElement(required = true)
    private String clinicalSummary;

    /** Maps to the same request record the JSON API uses, so both channels share one set of rules. */
    CreateReferralRequest toRequest() {
        return new CreateReferralRequest(
                messageId,
                patient == null ? null : new CreateReferralRequest.PatientData(
                        patient.getName(),
                        patient.getDateOfBirth() == null ? null : LocalDate.parse(patient.getDateOfBirth().trim()),
                        patient.getHealthIdentifier()),
                referrer == null ? null : new CreateReferralRequest.ReferrerData(
                        referrer.getName(),
                        referrer.getPracticeCode()),
                specialty == null ? null : Specialty.valueOf(specialty.trim()),
                requestedPriority == null ? null : Priority.valueOf(requestedPriority.trim()),
                clinicalSummary);
    }
}
