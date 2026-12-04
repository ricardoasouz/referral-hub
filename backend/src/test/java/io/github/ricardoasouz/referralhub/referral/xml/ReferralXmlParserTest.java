package io.github.ricardoasouz.referralhub.referral.xml;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import io.github.ricardoasouz.referralhub.referral.Priority;
import io.github.ricardoasouz.referralhub.referral.Specialty;
import io.github.ricardoasouz.referralhub.referral.api.CreateReferralRequest;

/** XML parsing and validation, tested without Spring. */
class ReferralXmlParserTest {

    private final ReferralXmlParser parser = new ReferralXmlParser();

    @Test
    void parsesAValidMessage() throws IOException {
        CreateReferralRequest request = parser.parse(read("messages/referral-valid.xml"));

        assertThat(request.messageId()).isEqualTo("GP0421-2026-000187");
        assertThat(request.patient().name()).isEqualTo("Aoife Byrne");
        assertThat(request.patient().dateOfBirth()).isEqualTo(LocalDate.of(1984, 3, 12));
        assertThat(request.referrer().practiceCode()).isEqualTo("GP0421");
        assertThat(request.specialty()).isEqualTo(Specialty.CARDIOLOGY);
        assertThat(request.requestedPriority()).isEqualTo(Priority.SOON);
    }

    @Test
    void reportsEverySchemaErrorWithItsLine() throws IOException {
        String xml = read("messages/referral-invalid.xml");

        assertThatThrownBy(() -> parser.parse(xml))
                .isInstanceOfSatisfying(XmlMessageException.class, error -> {
                    assertThat(error.errors()).hasSizeGreaterThan(1);
                    assertThat(error.errors()).allSatisfy(problem -> assertThat(problem.line()).isPositive());
                    assertThat(error.errors()).anySatisfy(problem -> assertThat(problem.message()).contains("referrer"));
                    assertThat(error.errors()).anySatisfy(problem -> assertThat(problem.message()).contains("12/03/1984"));
                });
    }

    @Test
    void refusesADoctypeSoExternalEntitiesCannotBeRead() throws IOException {
        String xml = read("messages/referral-xxe.xml");

        // The event handler asks JAXB to continue after every error. The parser must still stop at the DOCTYPE
        // (line 2), so exactly one error: nothing after it, including the &secret; entity, is ever processed.
        assertThatThrownBy(() -> parser.parse(xml))
                .isInstanceOfSatisfying(XmlMessageException.class, error ->
                        assertThat(error.errors()).singleElement().satisfies(problem -> {
                            assertThat(problem.message()).containsIgnoringCase("DOCTYPE");
                            assertThat(problem.line()).isEqualTo(2);
                        }));
    }

    @Test
    void refusesMalformedXml() {
        assertThatThrownBy(() -> parser.parse("<referral xmlns=\"urn:referralhub:referral:v1\" messageId=\"X1\">"))
                .isInstanceOf(XmlMessageException.class);
    }

    @Test
    void refusesTheWrongNamespace() {
        String xml = "<referral messageId=\"GP0421-1\"><patient/></referral>";

        assertThatThrownBy(() -> parser.parse(xml)).isInstanceOf(XmlMessageException.class);
    }

    private static String read(String path) throws IOException {
        try (InputStream in = ReferralXmlParserTest.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalArgumentException("Missing test resource " + path);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
