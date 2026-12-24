-- notification-service owns this table. event_id is UNIQUE: the database itself stops a message from being processed twice.
CREATE TABLE notification_log (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    event_id       VARCHAR(36)  NOT NULL,
    event_type     VARCHAR(60)  NOT NULL,
    message        VARCHAR(500),
    channel        VARCHAR(20)  NOT NULL,
    status         VARCHAR(20)  NOT NULL,
    correlation_id VARCHAR(64),
    created_at     TIMESTAMP    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_notification_event UNIQUE (event_id)
) ENGINE=InnoDB;
