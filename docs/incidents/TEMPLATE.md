# YYYY-MM-DD: short title

- Severity: (page / ticket)
- Duration: (from first symptom to resolution)
- Correlation ids: (one or two that show the problem)

## Impact

Who or what was affected, and how much (requests, referrals, notifications delayed). No patient data here.

## Timeline

| Time | Event |
| --- | --- |
| hh:mm | First symptom (alert, report, failing test) |
| hh:mm | ... |
| hh:mm | Resolved |

## Root cause

What actually caused it, with the evidence: logs, SQL, the failing test. Ask "why" until you reach something
you can change.

## Fix

The change that removed the cause (link to the pull request), and the regression test that proves it.

## Prevention

What stops this happening again or catches it sooner: a test, an alert, a runbook entry, a design change.
