package com.p2ka.clinic_booking.mapper;

import com.p2ka.clinic_booking.model.Admin;
import org.mapstruct.InheritConfiguration;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.security.oauth2.jwt.Jwt;

@Mapper(config = JwtUserMapperConfig.class)
public interface AdminMapper extends JwtClaimMapper {
    @InheritConfiguration(name = "jwtToUser")
    @Mapping(target = "photo", ignore = true)
    Admin jwtToAdmin(Jwt jwtToken);

}
