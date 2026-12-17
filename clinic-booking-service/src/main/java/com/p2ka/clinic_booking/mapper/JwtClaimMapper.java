package com.p2ka.clinic_booking.mapper;

import org.springframework.security.oauth2.jwt.Jwt;

/** Shared accessors for the Keycloak claims used to provision application users. */
public interface JwtClaimMapper {
    default String getSubject(Jwt jwtToken) {
        return jwtToken.getSubject();
    }

    default String getEmail(Jwt jwtToken) {
        return jwtToken.getClaimAsString("email");
    }

    default String getGivenName(Jwt jwtToken) {
        return jwtToken.getClaimAsString("given_name");
    }

    default String getFamilyName(Jwt jwtToken) {
        return jwtToken.getClaimAsString("family_name");
    }

    default String getPhoneNumber(Jwt jwtToken) {
        return jwtToken.getClaimAsString("phone_number");
    }

    default String getGender(Jwt jwtToken) {
        return jwtToken.getClaimAsString("gender");
    }
}
