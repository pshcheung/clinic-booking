package com.p2ka.clinic_booking.dto;

import java.util.List;
import com.p2ka.clinic_booking.model.ApplicationAccessAuditEntry;

public record ManagerEmployeeView(
        String id, String subject, String firstName, String lastName, String emailAddress,
        String contactPhoneNumber, String gender, String birthDate, String addressLine1,
        String addressLine2, String city, String province, String status,
        Integer yearsOfExperience, String description, List<String> specializations,
        Boolean applicationAccessEnabled, List<ApplicationAccessAuditEntry> applicationAccessHistory) { }
