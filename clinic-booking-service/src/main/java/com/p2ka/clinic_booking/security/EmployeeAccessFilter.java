package com.p2ka.clinic_booking.security;

import com.p2ka.clinic_booking.service.AuthenticatedUserProvisioningService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class EmployeeAccessFilter extends OncePerRequestFilter {
    private final AuthenticatedUserProvisioningService provisioning;

    public EmployeeAccessFilter(AuthenticatedUserProvisioningService provisioning) {
        this.provisioning = provisioning;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()) {
            if (provisioning.provision(authentication)) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "Application access is disabled");
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
