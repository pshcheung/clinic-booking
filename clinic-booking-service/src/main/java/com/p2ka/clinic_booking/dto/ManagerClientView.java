package com.p2ka.clinic_booking.dto;

import com.p2ka.clinic_booking.model.ApplicationAccessAuditEntry;
import java.util.List;

public record ManagerClientView(
        String id, String subject, String firstName, String lastName, String emailAddress,
        String contactPhoneNumber, String gender, String birthDate, String addressLine1,
        String addressLine2, String city, String province, String status,
        Boolean applicationAccessEnabled, List<ApplicationAccessAuditEntry> applicationAccessHistory) { }
