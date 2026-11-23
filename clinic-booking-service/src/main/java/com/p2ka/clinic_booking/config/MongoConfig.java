package com.p2ka.clinic_booking.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.config.EnableMongoAuditing;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import com.p2ka.clinic_booking.model.Appointment;
import com.p2ka.clinic_booking.model.Timeslot;

@Configuration
@EnableMongoAuditing // This annotation activates the automatic tracking
public class MongoConfig {
    @Bean
    ApplicationRunner ensureWorkflowIndexes(MongoTemplate mongoTemplate) {
        return args -> {
            mongoTemplate.indexOps(Appointment.class).ensureIndex(new Index()
                    .on("status", Sort.Direction.ASC)
                    .on("startDateTime", Sort.Direction.ASC)
                    .on("_id", Sort.Direction.ASC)
                    .named("appointment_status_start_idx"));
            mongoTemplate.indexOps(Appointment.class).ensureIndex(new Index()
                    .on("assignedTherapist.subject", Sort.Direction.ASC)
                    .on("status", Sort.Direction.ASC)
                    .on("startDateTime", Sort.Direction.ASC)
                    .named("appointment_therapist_status_start_idx"));
            mongoTemplate.indexOps(Timeslot.class).ensureIndex(new Index()
                    .on("status", Sort.Direction.ASC)
                    .on("startDateTime", Sort.Direction.ASC)
                    .on("_id", Sort.Direction.ASC)
                    .named("timeslot_status_start_idx"));
            mongoTemplate.indexOps(Timeslot.class).ensureIndex(new Index()
                    .on("status", Sort.Direction.ASC)
                    .on("servicesToProvide.code", Sort.Direction.ASC)
                    .on("startDateTime", Sort.Direction.ASC)
                    .named("timeslot_skill_availability_idx"));
        };
    }
}
