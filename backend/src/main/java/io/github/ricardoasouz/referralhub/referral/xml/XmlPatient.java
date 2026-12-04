package io.github.ricardoasouz.referralhub.referral.xml;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;

@XmlAccessorType(XmlAccessType.FIELD)
public class XmlPatient {

    @XmlElement(required = true)
    private String name;

    /** Kept as text: the XSD has already checked it is a plain yyyy-MM-dd date. */
    @XmlElement(required = true)
    private String dateOfBirth;

    @XmlElement(required = true)
    private String healthIdentifier;

    public String getName() {
        return name;
    }

    public String getDateOfBirth() {
        return dateOfBirth;
    }

    public String getHealthIdentifier() {
        return healthIdentifier;
    }
}
