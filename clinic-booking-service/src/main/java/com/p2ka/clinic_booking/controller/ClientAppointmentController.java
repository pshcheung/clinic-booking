package com.p2ka.clinic_booking.controller;

import com.p2ka.clinic_booking.dto.AdminAppointmentDto;
import com.p2ka.clinic_booking.dto.ClientAppointmentRequestDto;
import com.p2ka.clinic_booking.service.AppointmentWorkflowService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/client/appointments")
@PreAuthorize("hasRole('clinic_client_role')")
public class ClientAppointmentController {
    private final AppointmentWorkflowService workflowService;

    public ClientAppointmentController(AppointmentWorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @PostMapping("/request")
    public AdminAppointmentDto requestAppointment(
            @Valid @RequestBody ClientAppointmentRequestDto request,
            @AuthenticationPrincipal Jwt jwt) {
        return workflowService.createClientRequest(request, jwt);
    }
}
