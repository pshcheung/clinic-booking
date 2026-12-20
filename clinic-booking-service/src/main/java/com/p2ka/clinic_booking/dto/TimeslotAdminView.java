package com.p2ka.clinic_booking.dto;

import java.time.LocalDateTime;
import java.util.List;

public record TimeslotAdminView(
        String id,
        String therapistSubject,
        String therapistName,
        List<String> serviceCodes,
        LocalDateTime startDateTime,
        LocalDateTime endDateTime,
        String status) {
}
