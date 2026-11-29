package com.p2ka.clinic_booking.controller;

import com.p2ka.clinic_booking.dto.AdminAppointmentDto;
import com.p2ka.clinic_booking.dto.ClientAppointmentRequest;
import com.p2ka.clinic_booking.service.AppointmentWorkflowService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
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
    private final ClientRepository clientRepository;

    public ClientAppointmentController(AppointmentWorkflowService workflowService, ClientRepository clientRepository) {
        this.workflowService = workflowService;
        this.clientRepository = clientRepository;
    }

    @PostMapping("/request")
    public AdminAppointmentDto requestAppointment(
            @Valid @RequestBody ClientAppointmentRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        Client client = clientRepository.findBySubject(jwt.getSubject()).orElseGet(() -> {
            Client newClient = new Client();
            newClient.setSubject(jwt.getSubject());
            newClient.setEmailAddress(jwt.getClaimAsString("email"));
            newClient.setFirstName(jwt.getClaimAsString("given_name"));
            newClient.setLastName(jwt.getClaimAsString("family_name"));
            newClient.setContactPhoneNumber(jwt.getClaimAsString("phone_number"));
            newClient.setChannel(Client.ChannelType.WEB);
            return clientRepository.save(newClient);
        });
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

    @GetMapping("/eligible-therapists")
    public List<AdminTherapistOptionDto> eligibleTherapists(
            @RequestParam(name = "serviceCodes") List<String> serviceCodes,
            @RequestParam(name = "startDateTime") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDateTime,
            @RequestParam(name = "endDateTime") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDateTime) {
        return workflowService.clientEligibleTherapists(serviceCodes, startDateTime, endDateTime);
    }
}
