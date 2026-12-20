package com.p2ka.clinic_booking.mapper;

import com.p2ka.clinic_booking.model.Client;
import org.mapstruct.InheritConfiguration;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.security.oauth2.jwt.Jwt;

@Mapper(config = JwtUserMapperConfig.class)
public interface ClientMapper extends JwtClaimMapper {
    @InheritConfiguration(name = "jwtToUser")
    @Mapping(target = "referredBy", ignore = true)
    @Mapping(target = "channel", ignore = true)
    @Mapping(target = "appointments", ignore = true)
    Client jwtToClient(Jwt jwtToken);

}
