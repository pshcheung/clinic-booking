package com.p2ka.clinic_booking.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateAppointmentStatusDto(@NotBlank String status) {
}
