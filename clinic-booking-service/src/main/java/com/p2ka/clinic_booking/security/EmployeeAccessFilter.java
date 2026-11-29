package com.p2ka.clinic_booking.security;

import com.p2ka.clinic_booking.repository.TherapistRepository;
import com.p2ka.clinic_booking.repository.ClientRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class EmployeeAccessFilter extends OncePerRequestFilter {
    private final TherapistRepository therapists;
    private final ClientRepository clients;

    public EmployeeAccessFilter(TherapistRepository therapists, ClientRepository clients) {
        this.therapists = therapists;
        this.clients = clients;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated() && !hasPrivilegedAccess(authentication)) {
            var therapist = therapists.findBySubject(authentication.getName());
            var client = clients.findBySubject(authentication.getName());
            boolean employeeDisabled = therapist.isPresent() && (Boolean.FALSE.equals(therapist.get().getApplicationAccessEnabled())
                    || "DISABLED".equalsIgnoreCase(therapist.get().getStatus()));
            boolean clientDisabled = client.isPresent() && Boolean.FALSE.equals(client.get().getApplicationAccessEnabled());
            if (employeeDisabled || clientDisabled) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "Application access is disabled");
                return;
            }
        }
        chain.doFilter(request, response);
    }

    private boolean hasPrivilegedAccess(Authentication authentication) {
        return authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                .anyMatch(role -> role.equals("ROLE_clinic_manager_role") || role.equals("ROLE_clinic_admin_role"));
    }
}
