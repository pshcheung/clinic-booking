package com.p2ka.clinic_booking.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "appointments")
public class Appointment extends BaseEntity {
    private LocalDateTime startDateTime;
    private LocalDateTime endDateTime;
    private Therapist therapist;  // Requested or assigned
    private Client requestedBy;
    private String clientSubject;
    private String clientName;
    private String clientEmail;
    private String clientPhone;
    private List<String> requestedServiceCodes;
    private String comments;
    private AppointmentSource source;
    private AppointmentStatus status;

    public enum AppointmentSource {
        ONLINE,
        WALK_IN,
        PHONE_IN
    }

    public enum AppointmentStatus {
        REQUESTED("RQT"),
        ACCEPTED("ACP"),
        REJECTED("RJT"),
        CANCELLED("CNL"),
        UNATTENDED("UAT"),
        COMPLETED("CMP");

        AppointmentStatus(String type) {
        }
    }
}
