package com.example.insurance.evrisk.governance;

import java.time.Clock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Default sink used until the platform audit sink is wired in: writes structured lines to the
 * application log.
 *
 * <p>TODO: replace with an append only sink (WORM object storage or the enterprise audit topic)
 * that satisfies retention and non repudiation requirements before production use.</p>
 */
public class StructuredLogAuditTrailPublisher extends AbstractAuditTrailPublisher {

    private static final Logger audit = LoggerFactory.getLogger("EV_RISK_AUDIT");

    public StructuredLogAuditTrailPublisher(Clock clock) {
        super(clock);
    }

    @Override
    protected void write(AuditEvent event) {
        audit.info(
                "eventId={} type={} actor={} correlationId={} resource={} outcome={} occurredAt={} attributes={}",
                event.eventId(),
                event.type(),
                event.actor(),
                event.correlationId(),
                event.resource(),
                event.outcome(),
                event.occurredAt(),
                event.attributes());
    }
}
