package io.github.ricardoasouz.referralhub.referral.api;

import java.net.URI;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Valid;
import jakarta.validation.Validator;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import io.github.ricardoasouz.referralhub.referral.Channel;
import io.github.ricardoasouz.referralhub.referral.Priority;
import io.github.ricardoasouz.referralhub.referral.ReceiveResult;
import io.github.ricardoasouz.referralhub.referral.ReferralFilter;
import io.github.ricardoasouz.referralhub.referral.ReferralService;
import io.github.ricardoasouz.referralhub.referral.ReferralStatus;
import io.github.ricardoasouz.referralhub.referral.Specialty;
import io.github.ricardoasouz.referralhub.referral.xml.ReferralXmlParser;
import io.github.ricardoasouz.referralhub.referral.xml.XmlMessageException;
import io.github.ricardoasouz.referralhub.web.ApiError;
import io.github.ricardoasouz.referralhub.web.RequestValidationException;

/**
 * Referral API. Intake accepts JSON or XML on the same URL, selected by Content-Type.
 * Responses are JSON; errors use RFC 9457 Problem Details (see ApiExceptionHandler).
 */
@RestController
@RequestMapping("/api/referrals")
public class ReferralController {

    /** Referral messages are small; anything bigger than this is refused before parsing. */
    private static final int MAX_XML_CHARS = 64 * 1024;

    private final ReferralService service;
    private final ReferralXmlParser xmlParser;
    private final Validator validator;

    public ReferralController(ReferralService service, ReferralXmlParser xmlParser, Validator validator) {
        this.service = service;
        this.xmlParser = xmlParser;
        this.validator = validator;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ReferralDetail> receiveJson(@Valid @RequestBody CreateReferralRequest request) {
        return toResponse(service.receive(request.toNewReferral(), Channel.JSON_API));
    }

    @PostMapping(consumes = {MediaType.APPLICATION_XML_VALUE, MediaType.TEXT_XML_VALUE},
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ReferralDetail> receiveXml(@RequestBody String xml) {
        if (xml.length() > MAX_XML_CHARS) {
            throw new XmlMessageException("The XML message is larger than 64 KB.", List.of());
        }
        CreateReferralRequest request = xmlParser.parse(xml);
        validate(request);
        return toResponse(service.receive(request.toNewReferral(), Channel.XML_GATEWAY));
    }

    @GetMapping
    public PageResponse<ReferralSummary> search(@RequestParam(required = false) ReferralStatus status,
                                                @RequestParam(required = false) Priority priority,
                                                @RequestParam(required = false) Specialty specialty,
                                                @RequestParam(defaultValue = "false") boolean overdue,
                                                @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "20") int size) {
        return service.search(new ReferralFilter(status, priority, specialty, overdue), page, size);
    }

    @GetMapping("/stats")
    public ReferralStats stats() {
        return service.stats();
    }

    @GetMapping("/{id}")
    public ReferralDetail get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PostMapping("/{id}/triage")
    public ReferralDetail triage(@PathVariable UUID id, @Valid @RequestBody TriageRequest request) {
        return service.triage(id, request.version(), request.priority(), request.note(), request.clinician());
    }

    @PostMapping("/{id}/schedule")
    public ReferralDetail schedule(@PathVariable UUID id, @Valid @RequestBody ScheduleRequest request) {
        return service.schedule(id, request.version(), request.appointmentDate(), request.clinician());
    }

    @PostMapping("/{id}/complete")
    public ReferralDetail complete(@PathVariable UUID id, @Valid @RequestBody CompleteRequest request) {
        return service.complete(id, request.version(), request.clinician());
    }

    @PostMapping("/{id}/reject")
    public ReferralDetail reject(@PathVariable UUID id, @Valid @RequestBody RejectRequest request) {
        return service.reject(id, request.version(), request.reason(), request.clinician());
    }

    /** 201 for a new referral; 200 plus Idempotent-Replay for a message id received before. */
    private ResponseEntity<ReferralDetail> toResponse(ReceiveResult result) {
        if (!result.created()) {
            return ResponseEntity.ok().header("Idempotent-Replay", "true").body(result.referral());
        }
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{id}")
                .buildAndExpand(result.referral().id())
                .toUri();
        return ResponseEntity.created(location).body(result.referral());
    }

    /** XML that passed the schema still has to pass the same business rules as JSON. */
    private void validate(CreateReferralRequest request) {
        Set<ConstraintViolation<CreateReferralRequest>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            List<ApiError> errors = violations.stream()
                    .map(violation -> ApiError.ofField(violation.getPropertyPath().toString(), violation.getMessage()))
                    .sorted(Comparator.comparing(ApiError::field))
                    .toList();
            throw new RequestValidationException("The XML message is valid against the schema but breaks business rules.",
                    errors);
        }
    }
}
