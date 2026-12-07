package com.p2ka.clinic_booking.service;

import com.p2ka.clinic_booking.mapper.AdminMapper;
import com.p2ka.clinic_booking.mapper.ClientMapper;
import com.p2ka.clinic_booking.mapper.ManagerMapper;
import com.p2ka.clinic_booking.mapper.TherapistMapper;
import com.p2ka.clinic_booking.model.Admin;
import com.p2ka.clinic_booking.model.Client;
import com.p2ka.clinic_booking.model.Manager;
import com.p2ka.clinic_booking.model.Therapist;
import com.p2ka.clinic_booking.repository.AdminRepository;
import com.p2ka.clinic_booking.repository.ClientRepository;
import com.p2ka.clinic_booking.repository.ManagerRepository;
import com.p2ka.clinic_booking.repository.TherapistRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AuthenticatedUserProvisioningService {
    private static final String CLIENT_ROLE = "ROLE_clinic_client_role";
    private static final String THERAPIST_ROLE = "ROLE_clinic_therapist_role";
    private static final String MANAGER_ROLE = "ROLE_clinic_manager_role";
    private static final String ADMIN_ROLE = "ROLE_clinic_admin_role";

    private final ClientRepository clientRepository;
    private final TherapistRepository therapistRepository;
    private final AdminRepository adminRepository;
    private final ManagerRepository managerRepository;

    private final AdminMapper adminMapper;
    private final ClientMapper clientMapper;
    private final ManagerMapper managerMapper;
    private final TherapistMapper therapistMapper;

    public AuthenticatedUserProvisioningService(ClientRepository clientRepository, TherapistRepository therapistRepository,
                                                AdminRepository adminRepository, ManagerRepository managerRepository,
                                                AdminMapper adminMapper,
                                                ClientMapper clientMapper, ManagerMapper managerMapper,
                                                TherapistMapper therapistMapper) {
        this.clientRepository = clientRepository;
        this.therapistRepository = therapistRepository;
        this.adminRepository = adminRepository;
        this.managerRepository = managerRepository;
        this.adminMapper = adminMapper;
        this.clientMapper = clientMapper;
        this.managerMapper = managerMapper;
        this.therapistMapper = therapistMapper;
    }

    public boolean provision(Authentication authentication) {
        if (!(authentication.getPrincipal() instanceof Jwt jwt) || jwt.getSubject() == null || jwt.getSubject().isBlank()) {
            return false;
        }

        Set<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).collect(Collectors.toSet());
        String subject = jwt.getSubject();

        Therapist therapist = roles.contains(THERAPIST_ROLE) ? getOrCreateTherapist(jwt) : null;
        Client client = roles.contains(CLIENT_ROLE) ? getOrCreateClient(jwt) : null;
        Admin admin = roles.contains(ADMIN_ROLE) ? getOrCreateAdmin(jwt) : null;
        Manager manager = roles.contains(MANAGER_ROLE) ? getOrCreateManager(jwt) : null;
        return therapist != null && Boolean.FALSE.equals(therapist.getAccessEnabled())
                || client != null && Boolean.FALSE.equals(client.getAccessEnabled())
                || admin != null && Boolean.FALSE.equals(admin.getAccessEnabled())
                || manager != null && Boolean.FALSE.equals(manager.getAccessEnabled());
    }

    private Client getOrCreateClient(Jwt jwt) {
        String subject = jwt.getSubject();
        var existing = clientRepository.findBySubject(subject);
        if (existing.isPresent()) return existing.get();
        Client client = clientMapper.jwtToClient(jwt);
        client.setChannel(Client.ChannelType.WEB);
        return saveOrReload(() -> clientRepository.save(client), () -> clientRepository.findBySubject(subject).orElseThrow());
    }

    public Client saveClient(Client client) {
        return clientRepository.save(client);
    }

    private Therapist getOrCreateTherapist(Jwt jwt) {
        String subject = jwt.getSubject();
        var existing = therapistRepository.findBySubject(subject);
        if (existing.isPresent()) return existing.get();
        Therapist therapist = therapistMapper.jwtToTherapist(jwt);
        return saveOrReload(() -> therapistRepository.save(therapist), () -> therapistRepository.findBySubject(subject).orElseThrow());
    }

    private Admin getOrCreateAdmin(Jwt jwt) {
        String subject = jwt.getSubject();
        var existing = adminRepository.findBySubject(subject);
        if (existing.isPresent()) return existing.get();
        Admin admin = adminMapper.jwtToAdmin(jwt);
        return saveOrReload(() -> adminRepository.save(admin), () -> adminRepository.findBySubject(subject).orElseThrow());
    }

    private Manager getOrCreateManager(Jwt jwt) {
        String subject = jwt.getSubject();
        var existing = managerRepository.findBySubject(subject);
        if (existing.isPresent()) return existing.get();
        Manager manager = managerMapper.jwtToManager(jwt);
        return saveOrReload(() -> managerRepository.save(manager), () -> managerRepository.findBySubject(subject).orElseThrow());
    }

    private <T> T saveOrReload(java.util.function.Supplier<T> save, java.util.function.Supplier<T> reload) {
        try {
            return save.get();
        } catch (DuplicateKeyException race) {
            return reload.get();
        }
    }
}
