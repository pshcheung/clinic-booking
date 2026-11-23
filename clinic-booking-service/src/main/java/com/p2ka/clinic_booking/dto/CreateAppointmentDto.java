package com.p2ka.clinic_booking.dto;

import com.p2ka.clinic_booking.model.Appointment;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.List;

public record CreateAppointmentDto(
        @NotBlank String clientName,
        String clientEmail,
        String clientPhone,
        @NotEmpty List<@NotBlank String> requestedServiceCodes,
        @NotNull LocalDateTime startDateTime,
        @NotNull LocalDateTime endDateTime,
        @NotBlank String therapistSubject,
        String comments,
        @NotNull Appointment.AppointmentSource source) {
}
