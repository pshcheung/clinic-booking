package com.p2ka.clinic_booking.repository;

import com.p2ka.clinic_booking.model.Admin;
import com.p2ka.clinic_booking.model.Manager;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface ManagerRepository extends MongoRepository<Manager, ObjectId> {
    Optional<Manager> findBySubject(String subject);
}
