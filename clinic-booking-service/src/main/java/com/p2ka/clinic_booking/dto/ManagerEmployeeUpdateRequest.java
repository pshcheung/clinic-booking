package com.p2ka.clinic_booking.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import java.time.LocalDate;
import java.util.List;

public record ManagerEmployeeUpdateRequest(
        @NotBlank String firstName,
        @NotBlank String lastName,
        String emailAddress,
        String contactPhoneNumber,
        String gender,
        LocalDate birthDate,
        String addressLine1,
        String addressLine2,
        String city,
        String province,
        @Min(0) Integer yearsOfExperience,
        String description,
        List<String> specializations) { }
