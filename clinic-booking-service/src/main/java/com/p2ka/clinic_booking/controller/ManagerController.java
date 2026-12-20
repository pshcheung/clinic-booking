package com.p2ka.clinic_booking.controller;

import com.p2ka.clinic_booking.dto.ManagerBusinessReport;
import com.p2ka.clinic_booking.dto.ManagerClientView;
import com.p2ka.clinic_booking.dto.ManagerEmployeeView;
import com.p2ka.clinic_booking.dto.ManagerEmployeeUpdateRequest;
import com.p2ka.clinic_booking.dto.UpdateApplicationAccessRequest;
import com.p2ka.clinic_booking.service.ManagerService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/manager")
@PreAuthorize("hasRole('clinic_manager_role')")
public class ManagerController {
    private final ManagerService managerService;

    public ManagerController(ManagerService managerService) { this.managerService = managerService; }

    @GetMapping("/employees")
    public Page<ManagerEmployeeView> employees(
            @RequestParam(required = false, defaultValue = "") String firstName,
            @RequestParam(required = false, defaultValue = "") String lastName,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return managerService.employees(firstName, lastName, page, size);
    }

    @PutMapping("/employees/{id}/access")
    public ManagerEmployeeView setEmployeeAccess(@PathVariable String id,
                                                 @Valid @RequestBody UpdateApplicationAccessRequest request,
                                                 @AuthenticationPrincipal Jwt jwt) {
        return managerService.setEmployeeAccess(id, request.enabled(), request.comment(), jwt.getSubject());
    }

    @PutMapping("/clients/{id}/access")
    public ManagerClientView setClientAccess(@PathVariable String id,
                                             @Valid @RequestBody UpdateApplicationAccessRequest request,
                                             @AuthenticationPrincipal Jwt jwt) {
        return managerService.setClientAccess(id, request.enabled(), request.comment(), jwt.getSubject());
    }

    @PutMapping("/employees/{id}")
    public ManagerEmployeeView updateEmployee(@PathVariable String id,
                                              @Valid @RequestBody ManagerEmployeeUpdateRequest request) {
        return managerService.updateEmployee(id, request);
    }

    @GetMapping("/clients")
    public Page<ManagerClientView> clients(
            @RequestParam(required = false, defaultValue = "") String firstName,
            @RequestParam(required = false, defaultValue = "") String lastName,
            @RequestParam(required = false, defaultValue = "") String phone,
            @RequestParam(required = false, defaultValue = "") String email,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return managerService.clients(firstName, lastName, phone, email, page, size);
    }

    @GetMapping("/reports/business")
    public ManagerBusinessReport report(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return managerService.report(startDate, endDate);
    }
}
