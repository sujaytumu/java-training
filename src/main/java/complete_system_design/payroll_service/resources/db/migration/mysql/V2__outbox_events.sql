-- CSD Phase 3: transactional outbox.
-- An event is saved in THIS table inside the same transaction as the business data.
-- OutboxPublisher sends PENDING rows to Kafka / RabbitMQ afterwards, so a broker outage can never lose an event.
CREATE TABLE outbox_events (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    event_id    VARCHAR(36)   NOT NULL,
    target      VARCHAR(10)   NOT NULL,   -- KAFKA or RABBIT
    destination VARCHAR(120)  NOT NULL,   -- Kafka topic or Rabbit exchange
    routing_key VARCHAR(120),             -- Kafka message key or Rabbit routing key
    payload     VARCHAR(4000) NOT NULL,   -- the EventEnvelope as JSON
    status      VARCHAR(10)   NOT NULL,   -- PENDING, SENT, FAILED
    attempts    INT           NOT NULL DEFAULT 0,
    last_error  VARCHAR(500),
    created_at  TIMESTAMP     NOT NULL,
    sent_at     TIMESTAMP     NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_outbox_event_target UNIQUE (event_id, target),
    INDEX ix_outbox_status_id (status, id)
);
