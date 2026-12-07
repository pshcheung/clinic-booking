package com.p2ka.clinic_booking.service;

import com.p2ka.clinic_booking.dto.ManagerBusinessReport;
import com.p2ka.clinic_booking.dto.ManagerClientView;
import com.p2ka.clinic_booking.dto.ManagerEmployeeView;
import com.p2ka.clinic_booking.dto.ManagerEmployeeUpdateRequest;
import com.p2ka.clinic_booking.model.ApplicationAccessAuditEntry;
import com.p2ka.clinic_booking.model.Appointment;
import com.p2ka.clinic_booking.model.Client;
import com.p2ka.clinic_booking.model.Therapist;
import com.p2ka.clinic_booking.model.ServiceType;
import com.p2ka.clinic_booking.repository.AppointmentsRepository;
import com.p2ka.clinic_booking.repository.ClientRepository;
import com.p2ka.clinic_booking.repository.TherapistRepository;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

@Service
public class ManagerService {
    private final TherapistRepository therapists;
    private final ClientRepository clients;
    private final AppointmentsRepository appointments;
    private final MongoTemplate mongoTemplate;
    private final ApplicationDataService applicationDataService;

    public ManagerService(TherapistRepository therapists, ClientRepository clients, AppointmentsRepository appointments, MongoTemplate mongoTemplate,
                          ApplicationDataService applicationDataService) {
        this.therapists = therapists;
        this.clients = clients;
        this.appointments = appointments;
        this.mongoTemplate = mongoTemplate;
        this.applicationDataService = applicationDataService;
    }

    public Page<ManagerEmployeeView> employees(String firstName, String lastName, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, Math.min(size, 100)),
                Sort.by(Sort.Order.asc("lastName"), Sort.Order.asc("firstName")));
        Query pageQuery = employeeSearchQuery(firstName, lastName).with(pageable);
        Query countQuery = employeeSearchQuery(firstName, lastName);
        java.util.List<Therapist> records = mongoTemplate.find(pageQuery, Therapist.class);
        long total = mongoTemplate.count(countQuery, Therapist.class);
        return new PageImpl<>(records.stream().map(this::employeeView).toList(), pageable, total);
    }

    private Query employeeSearchQuery(String firstName, String lastName) {
        Query query = new Query();
        String first = firstName == null ? "" : firstName.trim();
        String last = lastName == null ? "" : lastName.trim();
        if (!first.isEmpty()) query.addCriteria(Criteria.where("firstName").regex(java.util.regex.Pattern.quote(first), "i"));
        if (!last.isEmpty()) query.addCriteria(Criteria.where("lastName").regex(java.util.regex.Pattern.quote(last), "i"));
        return query;
    }

    public Page<ManagerClientView> clients(String firstName, String lastName, String phone, String email, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, Math.min(size, 100)),
                Sort.by(Sort.Order.asc("lastName"), Sort.Order.asc("firstName")));
        Query pageQuery = clientSearchQuery(firstName, lastName, phone, email).with(pageable);
        Query countQuery = clientSearchQuery(firstName, lastName, phone, email);
        java.util.List<Client> records = mongoTemplate.find(pageQuery, Client.class);
        long total = mongoTemplate.count(countQuery, Client.class);
        return new PageImpl<>(records.stream().map(c -> new ManagerClientView(id(c.getId()), c.getSubject(), c.getFirstName(),
                c.getLastName(), c.getEmailAddress(), c.getContactPhoneNumber(), c.getGender(),
                c.getDateOfBirth() == null ? null : c.getDateOfBirth().toString(), c.getAddressLine1(), c.getAddressLine2(),
                c.getCity(), c.getProvince(), c.getAccessEnabled(), accessHistory(c.getAccessHistory()))).toList(), pageable, total);
    }

    private Query clientSearchQuery(String firstName, String lastName, String phone, String email) {
        Query query = new Query();
        addPartialMatch(query, "firstName", firstName);
        addPartialMatch(query, "lastName", lastName);
        addPartialMatch(query, "contactPhoneNumber", phone);
        addPartialMatch(query, "emailAddress", email);
        return query;
    }

    private void addPartialMatch(Query query, String field, String value) {
        String term = value == null ? "" : value.trim();
        if (!term.isEmpty()) query.addCriteria(Criteria.where(field).regex(java.util.regex.Pattern.quote(term), "i"));
    }

    public ManagerEmployeeView setEmployeeAccess(String employeeId, boolean enabled, String comment, String managerSubject) {
        Therapist therapist = therapists.findById(parseId(employeeId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found"));
        applyAccessAction(therapist, enabled, comment, managerSubject);
        return employeeView(therapists.save(therapist));
    }

    public ManagerClientView setClientAccess(String clientId, boolean enabled, String comment, String managerSubject) {
        Client client = clients.findById(parseId(clientId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Client not found"));
        applyAccessAction(client, enabled, comment, managerSubject);
        Client saved = clients.save(client);
        return new ManagerClientView(id(saved.getId()), saved.getSubject(), saved.getFirstName(), saved.getLastName(),
                saved.getEmailAddress(), saved.getContactPhoneNumber(), saved.getGender(),
                saved.getDateOfBirth() == null ? null : saved.getDateOfBirth().toString(), saved.getAddressLine1(), saved.getAddressLine2(),
                saved.getCity(), saved.getProvince(), saved.getAccessEnabled(), accessHistory(saved.getAccessHistory()));
    }

    private void applyAccessAction(com.p2ka.clinic_booking.model.User user, boolean enabled, String comment, String managerSubject) {
        java.util.List<ApplicationAccessAuditEntry> history = new java.util.ArrayList<>(accessHistory(user.getAccessHistory()));
        history.add(new ApplicationAccessAuditEntry(enabled, comment.trim(), managerSubject, LocalDateTime.now()));
        user.setAccessEnabled(enabled);
        user.setAccessHistory(history);
    }

    private java.util.List<ApplicationAccessAuditEntry> accessHistory(java.util.List<ApplicationAccessAuditEntry> history) {
        return history == null ? java.util.List.of() : history;
    }

    public ManagerEmployeeView updateEmployee(String employeeId, ManagerEmployeeUpdateRequest request) {
        Therapist therapist = therapists.findById(parseId(employeeId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found"));
        java.util.Map<String, ServiceType> availableServices = applicationDataService.getServiceTypes().stream()
                .collect(java.util.stream.Collectors.toMap(ServiceType::getCode, service -> service));
        java.util.List<String> selectedCodes = request.specializations() == null ? java.util.List.of()
                : request.specializations().stream().filter(Objects::nonNull).distinct().toList();
        if (selectedCodes.stream().anyMatch(code -> !availableServices.containsKey(code))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown employee specialization");
        }
        therapist.setFirstName(request.firstName().trim());
        therapist.setLastName(request.lastName().trim());
        therapist.setEmailAddress(blankToNull(request.emailAddress()));
        therapist.setContactPhoneNumber(blankToNull(request.contactPhoneNumber()));
        therapist.setGender(blankToNull(request.gender()));
        therapist.setDateOfBirth(request.birthDate());
        therapist.setAddressLine1(blankToNull(request.addressLine1()));
        therapist.setAddressLine2(blankToNull(request.addressLine2()));
        therapist.setCity(blankToNull(request.city()));
        therapist.setProvince(blankToNull(request.province()));
        therapist.setYearsOfExperience(request.yearsOfExperience() == null ? 0 : request.yearsOfExperience());
        therapist.setDescription(blankToNull(request.description()));
        therapist.setSpecialization(selectedCodes.stream().map(availableServices::get).toList());
        return employeeView(therapists.save(therapist));
    }

    private String blankToNull(String value) { return value == null || value.isBlank() ? null : value.trim(); }

    public ManagerBusinessReport report(LocalDate start, LocalDate end) {
        if (start == null || end == null || end.isBefore(start))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid report date range");
        LocalDateTime from = start.atStartOfDay(), until = end.plusDays(1).atStartOfDay();
        Map<String, Long> statuses = new LinkedHashMap<>(), services = new LinkedHashMap<>(), byTherapist = new LinkedHashMap<>();
        java.util.Set<String> uniqueClients = new java.util.HashSet<>();
        long total = 0, completed = 0, cancelled = 0, requested = 0;
        for (Appointment appointment : appointments.findAll()) {
            if (appointment.getStartDateTime() == null || appointment.getStartDateTime().isBefore(from)
                    || !appointment.getStartDateTime().isBefore(until)) continue;
            total++;
            String status = appointment.getStatus() == null ? "UNKNOWN" : appointment.getStatus().name();
            statuses.merge(status, 1L, Long::sum);
            if (appointment.getStatus() == Appointment.AppointmentStatus.COMPLETED) completed++;
            if (appointment.getStatus() == Appointment.AppointmentStatus.CANCELLED) cancelled++;
            if (appointment.getStatus() == Appointment.AppointmentStatus.REQUESTED) requested++;
            Client client = appointment.getRequestedBy();
            String clientKey = appointment.getClientSubject() != null ? appointment.getClientSubject()
                    : client != null && client.getEmailAddress() != null ? client.getEmailAddress()
                    : client != null && client.getContactPhoneNumber() != null ? client.getContactPhoneNumber()
                    : client == null ? null : client.getFirstName() + " " + client.getLastName();
            if (clientKey != null) uniqueClients.add(clientKey.toLowerCase());
            if (appointment.getRequestedServiceCodes() != null) appointment.getRequestedServiceCodes()
                    .forEach(code -> services.merge(code, 1L, Long::sum));
            String therapist = appointment.getTherapist() == null ? "Unassigned"
                    : therapistName(appointment.getTherapist());
            byTherapist.merge(therapist, 1L, Long::sum);
        }
        return new ManagerBusinessReport(start.toString(), end.toString(), total, uniqueClients.size(),
                completed, cancelled, requested, statuses, services, byTherapist);
    }

    private ManagerEmployeeView employeeView(Therapist t) {
        return new ManagerEmployeeView(id(t.getId()), t.getSubject(), t.getFirstName(), t.getLastName(), t.getEmailAddress(),
                t.getContactPhoneNumber(), t.getGender(), t.getDateOfBirth() == null ? null : t.getDateOfBirth().toString(),
                t.getAddressLine1(), t.getAddressLine2(), t.getCity(), t.getProvince(),
                t.getYearsOfExperience(), t.getDescription(), t.getSpecialization() == null ? java.util.List.of()
                : t.getSpecialization().stream().filter(Objects::nonNull).map(s -> s.getCode()).toList(),
                t.getAccessEnabled(), accessHistory(t.getAccessHistory()));
    }

    private String therapistName(Therapist t) {
        String name = ((t.getFirstName() == null ? "" : t.getFirstName()) + " " + (t.getLastName() == null ? "" : t.getLastName())).trim();
        return name.isBlank() ? "Unknown" : name;
    }

    private String id(ObjectId id) { return id == null ? null : id.toHexString(); }
    private ObjectId parseId(String id) {
        try { return new ObjectId(id); }
        catch (RuntimeException ex) { throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found"); }
    }
}
