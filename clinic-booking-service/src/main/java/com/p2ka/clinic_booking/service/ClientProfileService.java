package com.p2ka.clinic_booking.service;

import com.p2ka.clinic_booking.dto.ClientProfileDto;
import com.p2ka.clinic_booking.model.Client;
import com.p2ka.clinic_booking.repository.ClientRepository;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

@Service
public class ClientProfileService {
    private final ClientRepository clients;

    public ClientProfileService(ClientRepository clients) {
        this.clients = clients;
    }

    public ClientProfileDto getProfile(Jwt jwt) {
        Client client = clients.findBySubject(jwt.getSubject()).orElseGet(() -> fromClaims(jwt));
        return toDto(client, jwt.getClaimAsString("email"));
    }

    public ClientProfileDto updateProfile(ClientProfileDto changes, Jwt jwt) {
        Client client = clients.findBySubject(jwt.getSubject()).orElseGet(() -> fromClaims(jwt));
        client.setSubject(jwt.getSubject());
        client.setEmailAddress(jwt.getClaimAsString("email"));
        client.setFirstName(clean(changes.firstName()));
        client.setLastName(clean(changes.lastName()));
        client.setBirthDate(changes.birthDate());
        client.setGender(clean(changes.gender()));
        client.setContactPhoneNumber(clean(changes.phoneNumber()));
        client.setAddressLine1(clean(changes.addressLine1()));
        client.setAddressLine2(clean(changes.addressLine2()));
        client.setCity(clean(changes.city()));
        client.setProvince(clean(changes.province()));
        return toDto(clients.save(client), jwt.getClaimAsString("email"));
    }

    private Client fromClaims(Jwt jwt) {
        Client client = new Client();
        client.setSubject(jwt.getSubject());
        client.setEmailAddress(jwt.getClaimAsString("email"));
        client.setFirstName(jwt.getClaimAsString("given_name"));
        client.setLastName(jwt.getClaimAsString("family_name"));
        client.setContactPhoneNumber(jwt.getClaimAsString("phone_number"));
        return client;
    }

    private ClientProfileDto toDto(Client client, String email) {
        return new ClientProfileDto(client.getFirstName(), client.getLastName(), client.getBirthDate(), client.getGender(),
                client.getContactPhoneNumber(), client.getAddressLine1(), client.getAddressLine2(), client.getCity(),
                client.getProvince(), email);
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
