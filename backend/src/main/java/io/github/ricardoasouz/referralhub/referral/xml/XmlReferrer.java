package io.github.ricardoasouz.referralhub.referral.xml;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;

@XmlAccessorType(XmlAccessType.FIELD)
public class XmlReferrer {

    @XmlElement(required = true)
    private String name;

    @XmlElement(required = true)
    private String practiceCode;

    public String getName() {
        return name;
    }

    public String getPracticeCode() {
        return practiceCode;
    }
}
