package com.p2ka.clinic_booking.repository;

import com.p2ka.clinic_booking.model.Appointment;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

public interface AppointmentsRepository extends MongoRepository<Appointment, ObjectId> {
    @Query("{ 'assignedTherapist.subject': ?0 }")
    List<Appointment> findByAssignedTherapistSubject(String subject);

    Page<Appointment> findByStatusOrderByStartDateTimeAsc(Appointment.AppointmentStatus status, Pageable pageable);

    @Query("{ 'assignedTherapist.subject': ?0, 'startDateTime': { '$gte': ?1, '$lt': ?2 } }")
    List<Appointment> findInPeriodForAssignedTherapist(
            String subject, LocalDateTime start, LocalDateTime endExclusive);

    @Query("{ 'assignedTherapist.subject': ?0, 'status': 'ACCEPTED', 'startDateTime': { '$lt': ?2 }, 'endDateTime': { '$gt': ?1 } }")
    List<Appointment> findOverlappingAcceptedAppointments(String therapistSubject, LocalDateTime start, LocalDateTime end);
}
