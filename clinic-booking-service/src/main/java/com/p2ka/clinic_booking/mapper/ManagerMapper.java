package com.p2ka.clinic_booking.mapper;

import com.p2ka.clinic_booking.model.Manager;
import org.mapstruct.InheritConfiguration;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.security.oauth2.jwt.Jwt;

@Mapper(config = JwtUserMapperConfig.class)
public interface ManagerMapper extends JwtClaimMapper {
    @InheritConfiguration(name = "jwtToUser")
    @Mapping(target = "photo", ignore = true)
    Manager jwtToManager(Jwt jwtToken);

}
