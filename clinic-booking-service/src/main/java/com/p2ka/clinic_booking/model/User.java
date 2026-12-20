package com.p2ka.clinic_booking.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.Indexed;

import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class User extends BaseEntity {
    @Indexed(unique = true, sparse = true)
    private String subject;  // unique id from the issuer.
    private String firstName;
    private String lastName;
    private String gender;
    private LocalDate dateOfBirth;
    private String emailAddress;
    private String contactPhoneNumber;
    private String addressLine1;
    private String addressLine2;
    private String city;
    private String province;
    private Boolean accessEnabled;
    private List<ApplicationAccessAuditEntry> accessHistory;
}
