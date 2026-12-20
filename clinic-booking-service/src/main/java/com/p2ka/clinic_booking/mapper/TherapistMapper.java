package com.p2ka.clinic_booking.mapper;

import com.p2ka.clinic_booking.model.Therapist;
import org.mapstruct.InheritConfiguration;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.security.oauth2.jwt.Jwt;

@Mapper(config = JwtUserMapperConfig.class)
public interface TherapistMapper extends JwtClaimMapper {
    @InheritConfiguration(name = "jwtToUser")
    @Mapping(target = "yearsOfExperience", ignore = true)
    @Mapping(target = "description", ignore = true)
    @Mapping(target = "photo", ignore = true)
    @Mapping(target = "specialization", ignore = true)
    @Mapping(target = "timeslots", ignore = true)
    @Mapping(target = "appointments", ignore = true)
    Therapist jwtToTherapist(Jwt jwtToken);

}
