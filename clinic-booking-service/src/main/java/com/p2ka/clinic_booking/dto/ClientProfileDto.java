package com.p2ka.clinic_booking.dto;

import java.time.LocalDate;

public record ClientProfileDto(
        String firstName,
        String lastName,
        LocalDate birthDate,
        String gender,
        String phoneNumber,
        String addressLine1,
        String addressLine2,
        String city,
        String province,
        String emailAddress) {
}
