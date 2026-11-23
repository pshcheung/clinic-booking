package com.p2ka.clinic_booking.dto;

import java.time.LocalDateTime;
import java.util.List;

public record AdminAppointmentDto(
        String id,
        String clientName,
        String clientEmail,
        String clientPhone,
        List<String> requestedServiceCodes,
        LocalDateTime startDateTime,
        LocalDateTime endDateTime,
        String assignedTherapistSubject,
        String assignedTherapistName,
        String comments,
        String source,
        String status) {
}
