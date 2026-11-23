package com.p2ka.clinic_booking.dto;

import jakarta.validation.constraints.NotBlank;

public record AssignAppointmentDto(@NotBlank String therapistSubject) {
}
