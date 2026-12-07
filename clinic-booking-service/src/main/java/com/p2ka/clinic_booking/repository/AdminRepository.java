package com.p2ka.clinic_booking.repository;

import com.p2ka.clinic_booking.model.Admin;
import com.p2ka.clinic_booking.model.Client;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface AdminRepository extends MongoRepository<Admin, ObjectId> {
    Optional<Admin> findBySubject(String subject);
}
