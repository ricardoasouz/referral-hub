# 2026-12-04: XML intake returned only the first schema error

- Severity: ticket (found by the test suite before the first release)
- Duration: about 10 minutes, from the failing test to the fix
- Correlation ids: none. Found by a unit test before the service was ever deployed.

## Impact

None in production: the service had not been released. The first local `mvn verify` of the generated code
failed one test, `ReferralXmlParserTest.reportsEverySchemaErrorWithItsLine` (34 of 35 tests passed).

Had it shipped, a practice system sending an XML referral with several schema errors would have got only the first
one back. It would fix that, resend, and find the next, one round trip per error. That breaks the acceptance
criterion of RH-2 ("get every schema error back with its line number") and the example response in `docs/api.md`.
No referral was lost or wrongly accepted: an invalid message was still rejected with `400 invalid-xml` and nothing
was written to the database.

## Timeline

| Time | Event |
| --- | --- |
| 21:12 | First local `mvn verify` of the generated backend (JDK 21 container, Testcontainers PostgreSQL) |
| 21:16 | Build fails: the parser reports 1 error for `referral-invalid.xml`, the test expects more than 1 |
| 21:17 | Diagnostic program (outside the repository) compares the schema engine with the JAXB path; cause found |
| 21:18 | API test tightened to the response documented in `docs/api.md`; it fails too, as expected |
| 21:19 | Fix applied; `mvn verify` passes, 35 of 35 |

## Root cause

The sample `referral-invalid.xml` has two faults: a date of birth that is not `yyyy-MM-dd` (line 6) and no
`<referrer>` block (so `<specialty>` on line 9 is unexpected). The parser returned only the first error.

The diagnostic ran the same XSD and the same message three ways. It printed error codes and positions only, never
the message text, which echoes field values.

| Path | Errors reported | Severity |
| --- | --- | --- |
| `javax.xml.validation.Validator` on its own | 3: `cvc-pattern-valid` 6:46, `cvc-type.3.1.3` 6:46, `cvc-complex-type.2.4.a` 9:16 | `ERROR` |
| JAXB unmarshaller with the schema, handler always returns `true` | the same 3, unmarshalling completes | `FATAL_ERROR` |
| JAXB with the production handler | 1, then `UnmarshalException` | `FATAL_ERROR` |

Why:

1. Why only one error? The event handler returned `false` on the first event, so JAXB stopped unmarshalling.
2. Why `false`? The handler kept going only when `event.getSeverity() != FATAL_ERROR`, meaning "continue after schema
   errors, stop on unreadable input".
3. Why was an ordinary schema error `FATAL_ERROR`? The JAXB runtime reports every schema error as fatal.
   `ValidatingUnmarshaller` (jaxb-runtime 4.0.9) installs `org.glassfish.jaxb.runtime.v2.util.FatalAdapter` as the
   validator's error handler, and `FatalAdapter.error()` calls `fatalError()` (checked with `javap`). The schema
   engine itself reports them as `ERROR`, as the first row shows.
4. Why was it not caught when the code was written? The backend was generated without a compiler or test run in the
   loop, and the example in `docs/api.md` came from validating the sample with a plain `Validator`, the first row,
   not through JAXB. The API test only checked `errors[0].line`, so it could not see how many errors came back.

## Fix

`ReferralXmlParser`'s event handler now always returns `true`. Severity cannot separate schema errors from unreadable
input on this path, so it is no longer used to decide. Unreadable input still stops the parse: on malformed XML or a
DOCTYPE the SAX parser throws by itself, whatever the handler returns. The number of errors stays bounded, because
the request is limited to 64 KB and the schema has no repeating elements.

Tests:

- `ReferralXmlParserTest.reportsEverySchemaErrorWithItsLine` failed before the fix and passes after it.
- `ReferralApiIntegrationTest.invalidXmlIsRejectedWithLineNumbers` now asserts the documented response: 3 errors, the
  last on line 9 naming `referrer`. It failed before the fix and passes after it.
- `ReferralXmlParserTest.refusesADoctypeSoExternalEntitiesCannotBeRead` now asserts exactly one error, on the DOCTYPE
  line. This proves the parser still stops at the DOCTYPE now that the handler asks it to continue, so the external
  entity is never processed.

## Prevention

- The API test pins the error count and positions of the documented example, so `docs/api.md` and the code cannot
  drift apart silently.
- The XXE test pins "stop at the DOCTYPE" as its own assertion, independent of how the handler treats severity.
- ADR 0003 records that JAXB reports schema errors as fatal, for the next change to the parser.
- Lesson for AI-assisted work: code and docs written without running them are a draft. The first `mvn verify` is
  the real review, and examples in the docs should come from the code path the application actually uses.
