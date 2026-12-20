package com.p2ka.clinic_booking.controller;

import com.p2ka.clinic_booking.dto.AdminAppointmentDto;
import com.p2ka.clinic_booking.dto.ClientAdminView;
import com.p2ka.clinic_booking.dto.AdminTherapistOptionDto;
import com.p2ka.clinic_booking.dto.TimeslotAdminView;
import com.p2ka.clinic_booking.dto.AssignAppointmentDto;
import com.p2ka.clinic_booking.dto.CreateAppointmentDto;
import com.p2ka.clinic_booking.dto.TimeslotDecisionDto;
import com.p2ka.clinic_booking.dto.UpdateAppointmentStatusDto;
import com.p2ka.clinic_booking.dto.UpdateAdminTimeslotDto;
import com.p2ka.clinic_booking.service.AppointmentWorkflowService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasAnyRole('clinic_admin_role', 'clinic_manager_role')")
public class AdminWorkflowController {
    private final AppointmentWorkflowService workflowService;

    public AdminWorkflowController(AppointmentWorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @GetMapping("/appointments")
    public Page<AdminAppointmentDto> appointments(
            @RequestParam(name = "status", defaultValue = "REQUESTED") String status,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "25") int size) {
        return workflowService.appointments(status, page, size);
    }

    @GetMapping("/clients")
    public Page<ClientAdminView> searchClients(
            @RequestParam(name = "firstName", required = false) String firstName,
            @RequestParam(name = "lastName", required = false) String lastName,
            @RequestParam(name = "phone", required = false) String phone,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "25") int size) {
        return workflowService.searchClients(firstName, lastName, phone, page, size);
    }

    @GetMapping("/clients/appointments")
    public Page<AdminAppointmentDto> clientAppointments(
            @RequestParam(name = "email", required = false) String email,
            @RequestParam(name = "phone", required = false) String phone,
            @RequestParam(name = "name", required = false) String name,
            @RequestParam(name = "period", defaultValue = "FUTURE") String period,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "25") int size) {
        return workflowService.clientAppointments(email, phone, name, period, page, size);
    }

    @GetMapping("/appointments/eligible-therapists")
    public List<AdminTherapistOptionDto> eligibleTherapists(
            @RequestParam(name = "serviceCodes") List<String> serviceCodes,
            @RequestParam(name = "startDateTime") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDateTime,
            @RequestParam(name = "endDateTime") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDateTime) {
        return workflowService.eligibleTherapists(serviceCodes, startDateTime, endDateTime);
    }

    @PutMapping("/appointments/{id}/assignment")
    public AdminAppointmentDto assignAppointment(
            @PathVariable("id") String id, @Valid @RequestBody AssignAppointmentDto request) {
        return workflowService.assignRequestedAppointment(id, request.therapistSubject());
    }

    @PostMapping("/appointments")
    public AdminAppointmentDto createAppointment(@Valid @RequestBody CreateAppointmentDto request) {
        return workflowService.createAdminAppointment(request);
    }

    @PutMapping("/appointments/{id}/status")
    public AdminAppointmentDto updateAppointmentStatus(
            @PathVariable("id") String id, @Valid @RequestBody UpdateAppointmentStatusDto request) {
        return workflowService.updateAppointmentStatus(id, request.status());
    }

    @GetMapping("/timeslots")
    public Page<TimeslotAdminView> timeslots(
            @RequestParam(name = "status", defaultValue = "PROPOSED") String status,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "25") int size) {
        return workflowService.timeslots(status, page, size);
    }

    @PutMapping("/timeslots/{id}/decision")
    public TimeslotAdminView decideTimeslot(
            @PathVariable("id") String id, @Valid @RequestBody TimeslotDecisionDto request) {
        return workflowService.decideTimeslot(id, request.decision(), request.serviceCodes());
    }

    @PutMapping("/timeslots/{id}")
    public TimeslotAdminView updateTimeslot(
            @PathVariable("id") String id, @Valid @RequestBody UpdateAdminTimeslotDto request) {
        return workflowService.updateProposedTimeslot(id, request);
    }
}
