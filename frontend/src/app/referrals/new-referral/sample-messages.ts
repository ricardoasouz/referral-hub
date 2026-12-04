// Sample XML messages for the XML tab. All data is fictional.

export function validXmlMessage(messageId: string): string {
  return `<?xml version="1.0" encoding="UTF-8"?>
<referral xmlns="urn:referralhub:referral:v1" messageId="${messageId}">
  <patient>
    <name>Ciaran Doyle</name>
    <dateOfBirth>1975-09-09</dateOfBirth>
    <healthIdentifier>IHI-2218-6605</healthIdentifier>
  </patient>
  <referrer>
    <name>Dr Patrick Daly</name>
    <practiceCode>GP0763</practiceCode>
  </referrer>
  <specialty>RESPIRATORY</specialty>
  <requestedPriority>ROUTINE</requestedPriority>
  <clinicalSummary>Chronic cough for three months in a former smoker. Chest X-ray normal.</clinicalSummary>
</referral>
`;
}

/** Breaks the schema three ways, to show that every error comes back with its line number. */
export function invalidXmlMessage(messageId: string): string {
  return `<?xml version="1.0" encoding="UTF-8"?>
<referral xmlns="urn:referralhub:referral:v1" messageId="${messageId}">
  <patient>
    <name>Ciaran Doyle</name>
    <dateOfBirth>09/09/1975</dateOfBirth>
    <healthIdentifier>IHI-2218-6605</healthIdentifier>
  </patient>
  <specialty>CHEST</specialty>
  <requestedPriority>ROUTINE</requestedPriority>
  <clinicalSummary>Missing referrer, a non-ISO date of birth and an unknown specialty.</clinicalSummary>
</referral>
`;
}
