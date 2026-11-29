package com.p2ka.clinic_booking.controller;

import com.p2ka.clinic_booking.dto.ClientProfileDto;
import com.p2ka.clinic_booking.service.ClientProfileService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/client/profile")
@PreAuthorize("hasAnyRole('clinic_client_role', 'clinic_admin_role')")
public class ClientProfileController {
    private final ClientProfileService profiles;

    public ClientProfileController(ClientProfileService profiles) {
        this.profiles = profiles;
    }

    @GetMapping
    public ClientProfileDto getProfile(@AuthenticationPrincipal Jwt jwt) {
        return profiles.getProfile(jwt);
    }

    @PutMapping
    public ClientProfileDto updateProfile(@Valid @RequestBody ClientProfileDto changes, @AuthenticationPrincipal Jwt jwt) {
        return profiles.updateProfile(changes, jwt);
    }
}
