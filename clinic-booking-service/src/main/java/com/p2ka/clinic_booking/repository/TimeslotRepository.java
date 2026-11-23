package com.p2ka.clinic_booking.repository;

import com.p2ka.clinic_booking.model.Timeslot;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;

public interface TimeslotRepository extends MongoRepository<Timeslot, ObjectId> {
    List<Timeslot> findByTherapistSubject(String subject);
    Page<Timeslot> findByStatusOrderByStartDateTimeAsc(Timeslot.TimeslotStatus status, Pageable pageable);
    @Query("{ 'therapist.subject': ?0, 'startDateTime': { '$gte': ?1, '$lt': ?2 } }")
    List<Timeslot> findInPeriodForTherapist(
            String subject, LocalDateTime start, LocalDateTime endExclusive);

    @Query("{ 'status': 'ACCEPTED', 'startDateTime': { '$lte': ?1 }, 'endDateTime': { '$gte': ?2 }, 'servicesToProvide.code': { '$all': ?0 } }")
    List<Timeslot> findMatchingApprovedAvailability(List<String> serviceCodes, LocalDateTime start, LocalDateTime end);
    Optional<Timeslot> findByIdAndTherapistSubject(ObjectId id, String subject);
//    void saveAll(List<Timeslot> timeslots);

//    List<Timeslot> findByEmail(String email);
}
