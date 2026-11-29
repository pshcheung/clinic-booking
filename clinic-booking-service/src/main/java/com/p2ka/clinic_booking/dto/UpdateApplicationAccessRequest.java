package com.p2ka.clinic_booking.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UpdateApplicationAccessRequest(@NotNull Boolean enabled, @NotBlank String comment) { }
