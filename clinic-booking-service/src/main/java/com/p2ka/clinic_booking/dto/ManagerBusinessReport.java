package com.p2ka.clinic_booking.dto;

import java.util.Map;

public record ManagerBusinessReport(
        String startDate, String endDate, long appointmentCount, long uniqueClients,
        long completedCount, long cancelledCount, long requestedCount,
        Map<String, Long> appointmentsByStatus,
        Map<String, Long> appointmentsByService,
        Map<String, Long> appointmentsByTherapist) { }
