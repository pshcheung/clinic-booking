package com.p2ka.clinic_booking.service;

import com.p2ka.clinic_booking.dto.ClientProfileDto;
import com.p2ka.clinic_booking.model.Client;
import com.p2ka.clinic_booking.repository.ClientRepository;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

@Service
public class ClientProfileService {
    private final AuthenticatedUserProvisioningService provisioning;
    private final ClientRepository clients;

    public ClientProfileService(AuthenticatedUserProvisioningService provisioning, ClientRepository clients) {
        this.provisioning = provisioning;
        this.clients = clients;
    }

    public ClientProfileDto getProfile(Jwt jwt) {
        Client client = getClient(jwt);
        return toDto(client, jwt.getClaimAsString("email"));
    }

    public ClientProfileDto updateProfile(ClientProfileDto changes, Jwt jwt) {
        Client client = getClient(jwt);
        client.setSubject(jwt.getSubject());
        client.setEmailAddress(jwt.getClaimAsString("email"));
        client.setFirstName(clean(changes.firstName()));
        client.setLastName(clean(changes.lastName()));
        client.setDateOfBirth(changes.birthDate());
        client.setGender(clean(changes.gender()));
        client.setContactPhoneNumber(clean(changes.phoneNumber()));
        client.setAddressLine1(clean(changes.addressLine1()));
        client.setAddressLine2(clean(changes.addressLine2()));
        client.setCity(clean(changes.city()));
        client.setProvince(clean(changes.province()));
        return toDto(provisioning.saveClient(client), jwt.getClaimAsString("email"));
    }

    private Client getClient(Jwt jwt) {
        return clients.findBySubject(jwt.getSubject())
                .orElseThrow(() -> new IllegalStateException("Authenticated client was not provisioned"));
    }

    private ClientProfileDto toDto(Client client, String email) {
        return new ClientProfileDto(client.getFirstName(), client.getLastName(), client.getDateOfBirth(), client.getGender(),
                client.getContactPhoneNumber(), client.getAddressLine1(), client.getAddressLine2(), client.getCity(),
                client.getProvince(), email);
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
