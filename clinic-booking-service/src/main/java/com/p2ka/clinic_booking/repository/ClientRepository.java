package com.p2ka.clinic_booking.repository;

import com.p2ka.clinic_booking.model.Client;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface ClientRepository extends MongoRepository<Client, ObjectId> {
    Optional<Client> findBySubject(String subject);
}
