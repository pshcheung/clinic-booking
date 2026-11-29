package com.p2ka.clinic_booking.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.List;

public record ClientAppointmentRequest(
        @NotEmpty List<String> requestedServiceCodes,
        @NotNull LocalDateTime startDateTime,
        @NotNull LocalDateTime endDateTime,
        String comments,
        String therapistId) {
}
