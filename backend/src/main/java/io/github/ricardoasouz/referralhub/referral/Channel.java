package io.github.ricardoasouz.referralhub.referral;

/** How a referral reached the hospital. */
public enum Channel {
    /** JSON REST API, used by the web UI and modern practice systems. */
    JSON_API,
    /** XML messages validated against referral-v1.xsd, as sent by older practice systems. */
    XML_GATEWAY
}
