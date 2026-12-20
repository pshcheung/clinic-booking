package com.p2ka.clinic_booking.controller;

import com.p2ka.clinic_booking.dto.AdminAppointmentDto;
import com.p2ka.clinic_booking.dto.ClientAppointmentRequest;
import com.p2ka.clinic_booking.service.AppointmentWorkflowService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import com.p2ka.clinic_booking.dto.AdminTherapistOptionDto;
import com.p2ka.clinic_booking.model.Client;
import com.p2ka.clinic_booking.repository.ClientRepository;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/client/appointments")
@PreAuthorize("hasAnyRole('clinic_client_role', 'clinic_admin_role')")
public class ClientAppointmentController {
    private final AppointmentWorkflowService workflowService;
    private final ClientRepository clients;

    public ClientAppointmentController(AppointmentWorkflowService workflowService, ClientRepository clients) {
        this.workflowService = workflowService;
        this.clients = clients;
    }

    @PostMapping("/request")
    public AdminAppointmentDto requestAppointment(
            @Valid @RequestBody ClientAppointmentRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        Client client = clients.findBySubject(jwt.getSubject())
                .orElseThrow(() -> new IllegalStateException("Authenticated client was not provisioned"));
        return workflowService.createAppointmentRequest(request, jwt, client);
    }

    @GetMapping
    public Page<AdminAppointmentDto> appointments(
            @RequestParam(defaultValue = "FUTURE") String period,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @AuthenticationPrincipal Jwt jwt) {
        return workflowService.clientAppointmentsForSubject(jwt.getSubject(), period, page, size);
    }

    @PutMapping("/{id}")
    public AdminAppointmentDto updateAppointmentRequest(
            @PathVariable String id,
            @Valid @RequestBody ClientAppointmentRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return workflowService.updateClientAppointmentRequest(id, request, jwt.getSubject());
    }

    @PutMapping("/{id}/cancel")
    public AdminAppointmentDto cancelAppointment(
            @PathVariable String id,
            @AuthenticationPrincipal Jwt jwt) {
        return workflowService.cancelClientAppointment(id, jwt.getSubject());
    }

    @GetMapping("/eligible-therapists")
    public List<AdminTherapistOptionDto> eligibleTherapists(
            @RequestParam(name = "serviceCodes") List<String> serviceCodes,
            @RequestParam(name = "startDateTime") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDateTime,
            @RequestParam(name = "endDateTime") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDateTime) {
        return workflowService.clientEligibleTherapists(serviceCodes, startDateTime, endDateTime);
    }
}
