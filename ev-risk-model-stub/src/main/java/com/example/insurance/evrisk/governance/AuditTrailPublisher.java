package com.example.insurance.evrisk.governance;

import java.util.Map;

/** Contract for emitting audit records to the carrier's tamper evident audit store. */
public interface AuditTrailPublisher {

    void publish(AuditEventType type, String resource, String outcome, Map<String, String> attributes);
}
