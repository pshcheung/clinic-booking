package com.p2ka.clinic_booking.repository;

import com.p2ka.clinic_booking.model.Appointment;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.time.LocalDateTime;

public interface AppointmentsRepository extends MongoRepository<Appointment, ObjectId> {
//    List<Appointment> findByEmailAddress(String email);

//    List<Appointment> findBySlot(String slot);

/*    List<Appointment> findByDoctorname(String doctorname);
    List<Appointment> findByDoctornameIn(List<String> doctorNames);*/

    @Query("{ 'assignedTherapist.subject': ?0 }")
    List<Appointment> findByAssignedTherapistSubject(String subject);
    Page<Appointment> findByStatusOrderByStartDateTimeAsc(Appointment.AppointmentStatus status, Pageable pageable);
    @Query("{ 'assignedTherapist.subject': ?0, 'startDateTime': { '$gte': ?1, '$lt': ?2 } }")
    List<Appointment> findInPeriodForAssignedTherapist(
            String subject, LocalDateTime start, LocalDateTime endExclusive);

    @Query("{ 'assignedTherapist.subject': ?0, 'status': 'ACCEPTED', 'startDateTime': { '$lt': ?2 }, 'endDateTime': { '$gt': ?1 } }")
    List<Appointment> findOverlappingAcceptedAppointments(String therapistSubject, LocalDateTime start, LocalDateTime end);

/*    void updateAmstatus(String doctorname, String date);

    void updateNoonstatus(String doctorname, String date);

    void updatePmstatus(String doctorname, String date);

    void UpdatePatientid(String patientID, String doctorname, String patientname, String date);*/

}
