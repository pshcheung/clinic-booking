package com.p2ka.clinic_booking.controller;

import com.p2ka.clinic_booking.dto.LookupPeriodParameter;
import com.p2ka.clinic_booking.model.Appointment;
import com.p2ka.clinic_booking.model.Timeslot;
import com.p2ka.clinic_booking.dto.TimeslotDto;
import com.p2ka.clinic_booking.service.TherapistService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/therapists")
public class TherapistController {
    @Autowired
    private TherapistService therapistService;
    @GetMapping("/timeslots")
    @CrossOrigin(origins = "http://localhost:4200")
    @PreAuthorize("hasAnyRole('ROLE_clinic_therapist_role', 'ROLE_clinic_manager_role', 'ROLE_clinic_admin_role')")
    public ResponseEntity<List<TimeslotDto>> getTimeslots(
            @Valid @ModelAttribute("userForm") LookupPeriodParameter periodParameter,
            @AuthenticationPrincipal Jwt jwtToken) {
        return new ResponseEntity<>(therapistService.getTimeslots(jwtToken, periodParameter), HttpStatus.OK);
    }

    @GetMapping("/appointments")
    @CrossOrigin(origins = "http://localhost:4200")
    @PreAuthorize("hasAnyRole('ROLE_clinic_therapist_role', 'ROLE_clinic_manager_role', 'ROLE_clinic_admin_role')")
    public ResponseEntity<List<Appointment>> getAppointments(
            @Valid @ModelAttribute("userForm") LookupPeriodParameter periodParameter,
            @AuthenticationPrincipal Jwt jwtToken) {
        return ResponseEntity.ok(therapistService.getAppointments(jwtToken, periodParameter));
    }

    @PostMapping("/timeslots")
    @CrossOrigin(origins = "http://localhost:4200")
    @PreAuthorize("hasAnyRole('ROLE_clinic_therapist_role', 'ROLE_clinic_manager_role', 'ROLE_clinic_admin_role')")
    public String addTimeslots(@RequestBody List<TimeslotDto> timeslots,
                               @AuthenticationPrincipal Jwt jwtToken) {
        therapistService.saveTimeslots(timeslots, jwtToken);
        return "modified successfully !!!";
    }

    @PutMapping("/timeslots/{id}")
    @CrossOrigin(origins = "http://localhost:4200")
    @PreAuthorize("hasAnyRole('ROLE_clinic_therapist_role', 'ROLE_clinic_manager_role', 'ROLE_clinic_admin_role')")
    public ResponseEntity<Timeslot> updateTimeslot(@PathVariable String id,
                                                   @RequestBody TimeslotDto changes,
                                                   @AuthenticationPrincipal Jwt jwtToken) {
        return ResponseEntity.ok(therapistService.updatePendingTimeslot(id, changes, jwtToken));
    }
}
