package com.p2ka.clinic_booking.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.List;

public record TimeslotDecisionDto(@NotBlank String decision, List<String> serviceCodes) {
}
