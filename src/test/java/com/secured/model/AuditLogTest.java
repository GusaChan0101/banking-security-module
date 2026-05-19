package com.secured.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class AuditLogTest {

    @Test
    void createdAtFormattedReturnsEmptyWhenNull() {
        assertEquals("", new AuditLog().getCreatedAtFormatted());
    }

    @Test
    void createdAtFormattedReturnsCorrectPattern() {
        AuditLog log = new AuditLog();
        log.setCreatedAt(LocalDateTime.of(2024, 1, 15, 10, 30, 45));
        assertEquals("15/01/2024 10:30:45", log.getCreatedAtFormatted());
    }
}
