package com.p2ka.clinic_booking.model;

import java.time.LocalDateTime;

public record ApplicationAccessAuditEntry(boolean enabled, String comment, String updatedBy, LocalDateTime updatedAt) { }
