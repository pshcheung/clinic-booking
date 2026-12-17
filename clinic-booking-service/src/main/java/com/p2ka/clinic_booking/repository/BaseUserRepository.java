package com.p2ka.clinic_booking.repository;

import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.repository.NoRepositoryBean;

import java.util.Optional;

/** Common MongoDB repository contract for application records keyed by identity subject. */
@NoRepositoryBean
public interface BaseUserRepository<T> extends MongoRepository<T, ObjectId> {
    Optional<T> findBySubject(String subject);
}
