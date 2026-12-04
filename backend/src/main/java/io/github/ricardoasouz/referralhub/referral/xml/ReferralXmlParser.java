package io.github.ricardoasouz.referralhub.referral.xml;

import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;

import javax.xml.XMLConstants;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParserFactory;
import javax.xml.transform.sax.SAXSource;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;

import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.UnmarshalException;
import jakarta.xml.bind.Unmarshaller;
import jakarta.xml.bind.ValidationEvent;
import jakarta.xml.bind.ValidationEventLocator;

import org.springframework.stereotype.Component;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.XMLReader;

import io.github.ricardoasouz.referralhub.referral.api.CreateReferralRequest;
import io.github.ricardoasouz.referralhub.web.ApiError;

/**
 * Parses referral XML messages safely and validates them against {@code xsd/referral-v1.xsd}.
 *
 * <ul>
 *   <li>DOCTYPE declarations are refused, which blocks XXE (external entity) and entity-expansion attacks.</li>
 *   <li>Every schema error is collected with its line and column, so the sender can fix the whole
 *       message in one go instead of one error per attempt.</li>
 * </ul>
 */
@Component
public class ReferralXmlParser {

    public static final String NAMESPACE = "urn:referralhub:referral:v1";
    private static final String SCHEMA_RESOURCE = "/xsd/referral-v1.xsd";

    private final Schema schema;
    private final JAXBContext jaxbContext;

    public ReferralXmlParser() {
        try (InputStream xsd = ReferralXmlParser.class.getResourceAsStream(SCHEMA_RESOURCE)) {
            if (xsd == null) {
                throw new IllegalStateException("Schema not found on the classpath: " + SCHEMA_RESOURCE);
            }
            SchemaFactory schemaFactory = SchemaFactory.newDefaultInstance();
            schemaFactory.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            schemaFactory.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            this.schema = schemaFactory.newSchema(new StreamSource(xsd));
            this.jaxbContext = JAXBContext.newInstance(XmlReferral.class);
        } catch (IOException | SAXException | JAXBException e) {
            throw new IllegalStateException("Could not initialise the referral XML parser", e);
        }
    }

    public CreateReferralRequest parse(String xml) {
        List<ApiError> errors = new ArrayList<>();
        try {
            Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();
            unmarshaller.setSchema(schema);
            unmarshaller.setEventHandler(event -> {
                errors.add(toApiError(event));
                // Always continue, so the sender gets every schema error in one response. The severity cannot
                // decide this: JAXB reports every schema error as FATAL_ERROR (see
                // docs/incidents/2026-12-04-xml-only-first-schema-error.md). Input that cannot be read
                // (malformed XML, a DOCTYPE) still stops the parse, because the SAX parser itself throws.
                return true;
            });
            Object result = unmarshaller.unmarshal(secureSource(xml));
            if (!errors.isEmpty()) {
                throw new XmlMessageException("The XML message does not match schema referral-v1.xsd.", errors);
            }
            if (!(result instanceof XmlReferral referral)) {
                throw new XmlMessageException("The root element must be <referral> in namespace " + NAMESPACE + ".",
                        List.of());
            }
            return referral.toRequest();
        } catch (UnmarshalException e) {
            if (errors.isEmpty()) {
                errors.add(ApiError.general(rootCauseMessage(e)));
            }
            throw new XmlMessageException("The XML message could not be read.", errors);
        } catch (JAXBException | ParserConfigurationException | SAXException e) {
            throw new XmlMessageException("The XML message could not be read.",
                    List.of(ApiError.general(rootCauseMessage(e))));
        }
    }

    /** A SAX source whose parser refuses DOCTYPE and external entities. */
    private static SAXSource secureSource(String xml) throws ParserConfigurationException, SAXException {
        SAXParserFactory factory = SAXParserFactory.newDefaultInstance();
        factory.setNamespaceAware(true);
        factory.setXIncludeAware(false);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        XMLReader reader = factory.newSAXParser().getXMLReader();
        return new SAXSource(reader, new InputSource(new StringReader(xml)));
    }

    private static ApiError toApiError(ValidationEvent event) {
        ValidationEventLocator locator = event.getLocator();
        Integer line = locator != null && locator.getLineNumber() > 0 ? locator.getLineNumber() : null;
        Integer column = locator != null && locator.getColumnNumber() > 0 ? locator.getColumnNumber() : null;
        return ApiError.atPosition(line, column, event.getMessage());
    }

    private static String rootCauseMessage(Throwable error) {
        Throwable root = error;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        return root.getMessage() != null ? root.getMessage() : root.getClass().getSimpleName();
    }
}
