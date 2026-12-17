package com.p2ka.clinic_booking.mapper;

import com.p2ka.clinic_booking.model.User;
import org.mapstruct.MapperConfig;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingInheritanceStrategy;
import org.springframework.security.oauth2.jwt.Jwt;

/** Common JWT-to-user mapping inherited by each provisioned user role mapper. */
@MapperConfig(
        componentModel = MappingConstants.ComponentModel.SPRING,
        mappingInheritanceStrategy = MappingInheritanceStrategy.EXPLICIT)
public interface JwtUserMapperConfig {
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "subject", expression = "java(getSubject(jwtToken))")
    @Mapping(target = "firstName", expression = "java(getGivenName(jwtToken))")
    @Mapping(target = "lastName", expression = "java(getFamilyName(jwtToken))")
    @Mapping(target = "emailAddress", expression = "java(getEmail(jwtToken))")
    @Mapping(target = "contactPhoneNumber", expression = "java(getPhoneNumber(jwtToken))")
    @Mapping(target = "gender", expression = "java(getGender(jwtToken))")
    @Mapping(target = "dateOfBirth", ignore = true)
    @Mapping(target = "addressLine1", ignore = true)
    @Mapping(target = "addressLine2", ignore = true)
    @Mapping(target = "city", ignore = true)
    @Mapping(target = "province", ignore = true)
    @Mapping(target = "accessEnabled", constant = "true")
    @Mapping(target = "accessHistory", ignore = true)
    @Mapping(target = "createdDateTime", ignore = true)
    @Mapping(target = "lastUpdatedDateTime", ignore = true)
    @Mapping(target = "lastUpdatedBy", ignore = true)
    User jwtToUser(Jwt jwtToken);
}
