package com.p2ka.clinic_booking.service;

import com.p2ka.clinic_booking.dto.AdminAppointmentDto;
import com.p2ka.clinic_booking.dto.ClientAdminView;
import com.p2ka.clinic_booking.dto.AdminTherapistOptionDto;
import com.p2ka.clinic_booking.dto.TimeslotAdminView;
import com.p2ka.clinic_booking.dto.ClientAppointmentRequest;
import com.p2ka.clinic_booking.dto.CreateAppointmentDto;
import com.p2ka.clinic_booking.dto.UpdateAdminTimeslotDto;
import com.p2ka.clinic_booking.model.Appointment;
import com.p2ka.clinic_booking.model.Client;
import com.p2ka.clinic_booking.model.ServiceType;
import com.p2ka.clinic_booking.model.Therapist;
import com.p2ka.clinic_booking.model.Timeslot;
import com.p2ka.clinic_booking.repository.AppointmentsRepository;
import com.p2ka.clinic_booking.repository.TherapistRepository;
import com.p2ka.clinic_booking.repository.TimeslotRepository;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Comparator;
import java.util.ArrayList;
import java.util.Collections;

@Service
public class AppointmentWorkflowService {
    private final AppointmentsRepository appointmentsRepository;
    private final TimeslotRepository timeslotRepository;
    private final TherapistRepository therapistRepository;
    private final ApplicationDataService applicationDataService;

    public AppointmentWorkflowService(
            AppointmentsRepository appointmentsRepository,
            TimeslotRepository timeslotRepository,
            TherapistRepository therapistRepository,
            ApplicationDataService applicationDataService) {
        this.appointmentsRepository = appointmentsRepository;
        this.timeslotRepository = timeslotRepository;
        this.therapistRepository = therapistRepository;
        this.applicationDataService = applicationDataService;
    }

    public Page<AdminAppointmentDto> appointments(String status, int page, int size) {
        Appointment.AppointmentStatus parsedStatus = parseAppointmentStatus(status);
        return appointmentsRepository.findByStatusOrderByStartDateTimeAsc(parsedStatus, pageable(page, size))
                .map(this::toAdminDto);
    }

    public Page<ClientAdminView> searchClients(String firstName, String lastName, String phone, int page, int size) {
        String first = normalized(firstName), last = normalized(lastName), phoneTerm = normalized(phone);
        Map<String, Appointment> clients = new LinkedHashMap<>();
        for (Appointment appointment : appointmentsRepository.findAll()) {
            Client client = appointment.getRequestedBy();
            String[] name = splitName(clientName(client));
            if (!contains(name[0], first) || !contains(name[1], last) || !contains(client == null ? null : client.getContactPhoneNumber(), phoneTerm)) continue;
            String key = clientKey(appointment);
            Appointment current = clients.get(key);
            if (current == null || appointment.getStartDateTime() != null
                    && (current.getStartDateTime() == null || appointment.getStartDateTime().isAfter(current.getStartDateTime()))) {
                clients.put(key, appointment);
            }
        }
        List<ClientAdminView> result = clients.entrySet().stream().map(entry -> {
            Appointment appt = entry.getValue(); Client client = appt.getRequestedBy(); String[] name = splitName(clientName(client));
            return new ClientAdminView(entry.getKey(), name[0], name[1], client == null ? null : client.getEmailAddress(), client == null ? null : client.getContactPhoneNumber());
        }).sorted(Comparator.comparing(ClientAdminView::lastName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(ClientAdminView::firstName, String.CASE_INSENSITIVE_ORDER)).toList();
        Pageable pageable = pageable(page, size);
        int start = (int) Math.min(pageable.getOffset(), result.size());
        int end = Math.min(start + pageable.getPageSize(), result.size());
        return new PageImpl<>(result.subList(start, end), pageable, result.size());
    }

    public Page<AdminAppointmentDto> clientAppointments(String email, String phone, String name, String period, int page, int size) {
        if ((email == null || email.isBlank()) && (phone == null || phone.isBlank()) && (name == null || name.isBlank()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Client identity is required");
        boolean future;
        try { future = "FUTURE".equalsIgnoreCase(period); if (!future && !"PAST".equalsIgnoreCase(period)) throw new IllegalArgumentException(); }
        catch (RuntimeException ex) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Period must be FUTURE or PAST"); }
        LocalDateTime now = LocalDateTime.now();
        List<AdminAppointmentDto> result = appointmentsRepository.findAll().stream()
                .filter(a -> email != null && !email.isBlank() && a.getRequestedBy() != null && email.equalsIgnoreCase(a.getRequestedBy().getEmailAddress())
                        || phone != null && !phone.isBlank() && a.getRequestedBy() != null && phone.equals(a.getRequestedBy().getContactPhoneNumber())
                        || name != null && !name.isBlank() && name.equalsIgnoreCase(clientName(a.getRequestedBy())))
                .filter(a -> a.getStartDateTime() != null && (future != a.getStartDateTime().isBefore(now)))
                .sorted(Comparator.comparing(Appointment::getStartDateTime, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(this::toAdminDto).toList();
        if (!future) { result = new ArrayList<>(result); Collections.reverse(result); }
        Pageable pageable = pageable(page, size);
        int start = (int) Math.min(pageable.getOffset(), result.size()), end = Math.min(start + pageable.getPageSize(), result.size());
        return new PageImpl<>(result.subList(start, end), pageable, result.size());
    }

    private String normalized(String value) { return value == null ? "" : value.trim(); }
    private boolean contains(String value, String term) { return term.isEmpty() || value != null && value.toLowerCase(Locale.ROOT).contains(term.toLowerCase(Locale.ROOT)); }
    private String[] splitName(String value) {
        String name = value == null ? "" : value.trim(); int space = name.indexOf(' ');
        return space < 0 ? new String[]{name, ""} : new String[]{name.substring(0, space), name.substring(space + 1).trim()};
    }
    private String clientKey(Appointment a) {
        if (a.getClientSubject() != null && !a.getClientSubject().isBlank()) return "subject:" + a.getClientSubject();
        Client client = a.getRequestedBy();
        if (client != null && client.getEmailAddress() != null && !client.getEmailAddress().isBlank()) return "email:" + client.getEmailAddress().toLowerCase(Locale.ROOT);
        if (client != null && client.getContactPhoneNumber() != null && !client.getContactPhoneNumber().isBlank()) return "phone:" + client.getContactPhoneNumber();
        return "name:" + normalized(clientName(client)).toLowerCase(Locale.ROOT);
    }

    public Page<TimeslotAdminView> timeslots(String status, int page, int size) {
        Timeslot.TimeslotStatus parsedStatus = parseTimeslotStatus(status);
        return timeslotRepository.findByStatusOrderByStartDateTimeAsc(parsedStatus, pageable(page, size))
                .map(this::toAdminDto);
    }

    public Page<AdminAppointmentDto> clientAppointmentsForSubject(String subject, String period, int page, int size) {
        boolean future;
        if ("FUTURE".equalsIgnoreCase(period)) future = true;
        else if ("PAST".equalsIgnoreCase(period)) future = false;
        else throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Period must be FUTURE or PAST");
        LocalDateTime now = LocalDateTime.now();
        List<AdminAppointmentDto> results = appointmentsRepository.findAll().stream()
                .filter(appointment -> subject.equals(appointment.getClientSubject()))
                .filter(appointment -> appointment.getStartDateTime() != null
                        && (future != appointment.getStartDateTime().isBefore(now)))
                .sorted(Comparator.comparing(Appointment::getStartDateTime,
                        future ? Comparator.naturalOrder() : Comparator.reverseOrder()))
                .map(this::toAdminDto).toList();
        PageRequest request = pageable(page, size);
        int start = (int) Math.min(request.getOffset(), results.size());
        int end = Math.min(start + request.getPageSize(), results.size());
        return new PageImpl<>(results.subList(start, end), request, results.size());
    }

    public List<AdminTherapistOptionDto> eligibleTherapists(
            List<String> serviceCodes, LocalDateTime start, LocalDateTime end) {
        validateAppointmentWindow(start, end);
        List<String> normalizedCodes = normalizeServiceCodes(serviceCodes);
        List<Timeslot> availability = timeslotRepository.findMatchingApprovedAvailability(normalizedCodes, start, end);
        Map<String, Therapist> therapists = new LinkedHashMap<>();
        for (Timeslot slot : availability) {
            Therapist therapist = slot.getTherapist();
            if (therapist == null || therapist.getSubject() == null || therapist.getSubject().isBlank()) continue;
            if (!hasConflict(therapist.getSubject(), start, end)) therapists.putIfAbsent(therapist.getSubject(), therapist);
        }
        return therapists.values().stream()
                .map(therapist -> new AdminTherapistOptionDto(therapist.getSubject(), therapistName(therapist)))
                .toList();
    }

    public AdminAppointmentDto assignRequestedAppointment(String id, String therapistSubject) {
        Appointment appointment = findAppointment(id);
        if (appointment.getStatus() != Appointment.AppointmentStatus.REQUESTED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only requested appointments can be assigned");
        }
        Therapist therapist = requireEligibleTherapist(
                therapistSubject, appointment.getRequestedServiceCodes(), appointment.getStartDateTime(), appointment.getEndDateTime());
        appointment.setTherapist(therapist);
        appointment.setStatus(Appointment.AppointmentStatus.ACCEPTED);
        return toAdminDto(appointmentsRepository.save(appointment));
    }

    public AdminAppointmentDto createAdminAppointment(CreateAppointmentDto request) {
        validateAppointmentWindow(request.startDateTime(), request.endDateTime());
        if (request.source() == Appointment.AppointmentSource.ONLINE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Admin-created appointments must be walk-in or phone-in");
        }
        List<String> serviceCodes = normalizeServiceCodes(request.requestedServiceCodes());
        Therapist therapist = requireEligibleTherapist(
                request.therapistSubject(), serviceCodes, request.startDateTime(), request.endDateTime());
        Appointment appointment = new Appointment();
        String[] clientNameParts = splitName(request.clientName());
        Client client = new Client();
        client.setFirstName(clientNameParts[0]);
        client.setLastName(clientNameParts[1]);
        client.setEmailAddress(blankToNull(request.clientEmail()));
        client.setContactPhoneNumber(blankToNull(request.clientPhone()));
        appointment.setRequestedBy(client);
        appointment.setRequestedServiceCodes(serviceCodes);
        appointment.setStartDateTime(request.startDateTime());
        appointment.setEndDateTime(request.endDateTime());
        appointment.setTherapist(therapist);
        appointment.setComments(blankToNull(request.comments()));
        appointment.setSource(request.source());
        appointment.setStatus(Appointment.AppointmentStatus.ACCEPTED);
        return toAdminDto(appointmentsRepository.save(appointment));
    }

    public AdminAppointmentDto createAppointmentRequest(ClientAppointmentRequest request, Jwt jwt, Client client) {
        validateAppointmentWindow(request.startDateTime(), request.endDateTime());
        List<String> serviceCodes = normalizeServiceCodes(request.requestedServiceCodes());
        int duration = applicationDataService.getServiceTypes().stream()
                .filter(service -> serviceCodes.contains(service.getCode()))
                .mapToInt(ServiceType::getMinimumDuration).sum();
        if (duration == 0 || applicationDataService.getServiceTypes().stream()
                .filter(service -> serviceCodes.contains(service.getCode())).count() != serviceCodes.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown service code");
        }
        if (!request.startDateTime().plusMinutes(duration).equals(request.endDateTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Appointment duration must match the selected services");
        }
        Appointment appointment = new Appointment();
        appointment.setRequestedBy(client);
        appointment.setClientSubject(jwt.getSubject());
        appointment.setRequestedServiceCodes(serviceCodes);
        appointment.setStartDateTime(request.startDateTime());
        appointment.setEndDateTime(request.endDateTime());
        if (request.therapistId() != null && !request.therapistId().isBlank()) {
            appointment.setTherapist(requireEligibleTherapist(request.therapistId(),
                    appointment.getRequestedServiceCodes(), request.startDateTime(), request.endDateTime()));
        }
        appointment.setComments(blankToNull(request.comments()));
        appointment.setSource(Appointment.AppointmentSource.ONLINE);
        appointment.setStatus(Appointment.AppointmentStatus.REQUESTED);
        return toAdminDto(appointmentsRepository.save(appointment));
    }

    public AdminAppointmentDto updateClientAppointmentRequest(String id, ClientAppointmentRequest request, String subject) {
        Appointment appointment = findClientAppointment(id, subject);
        if (appointment.getStatus() != Appointment.AppointmentStatus.REQUESTED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only requested appointments can be updated");
        }
        validateAppointmentWindow(request.startDateTime(), request.endDateTime());
        List<String> serviceCodes = normalizeServiceCodes(request.requestedServiceCodes());
        int duration = applicationDataService.getServiceTypes().stream()
                .filter(service -> serviceCodes.contains(service.getCode()))
                .mapToInt(ServiceType::getMinimumDuration).sum();
        if (duration == 0 || applicationDataService.getServiceTypes().stream()
                .filter(service -> serviceCodes.contains(service.getCode())).count() != serviceCodes.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown service code");
        }
        if (!request.startDateTime().plusMinutes(duration).equals(request.endDateTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Appointment duration must match the selected services");
        }
        appointment.setRequestedServiceCodes(serviceCodes);
        appointment.setStartDateTime(request.startDateTime());
        appointment.setEndDateTime(request.endDateTime());
        appointment.setComments(blankToNull(request.comments()));
        appointment.setTherapist(null);
        return toAdminDto(appointmentsRepository.save(appointment));
    }

    public AdminAppointmentDto cancelClientAppointment(String id, String subject) {
        Appointment appointment = findClientAppointment(id, subject);
        if (appointment.getStatus() != Appointment.AppointmentStatus.REQUESTED
                && appointment.getStatus() != Appointment.AppointmentStatus.ACCEPTED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only requested or accepted appointments can be cancelled");
        }
        appointment.setStatus(Appointment.AppointmentStatus.CANCELLED);
        return toAdminDto(appointmentsRepository.save(appointment));
    }

    public List<AdminTherapistOptionDto> clientEligibleTherapists(List<String> serviceCodes, LocalDateTime start, LocalDateTime end) {
        return eligibleTherapists(serviceCodes, start, end);
    }

    public AdminAppointmentDto updateAppointmentStatus(String id, String status) {
        Appointment appointment = findAppointment(id);
        if (appointment.getStatus() != Appointment.AppointmentStatus.ACCEPTED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only accepted appointments can be completed or marked unattended");
        }
        Appointment.AppointmentStatus newStatus = parseAppointmentStatus(status);
        if (newStatus != Appointment.AppointmentStatus.COMPLETED && newStatus != Appointment.AppointmentStatus.UNATTENDED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status must be COMPLETED or UNATTENDED");
        }
        appointment.setStatus(newStatus);
        return toAdminDto(appointmentsRepository.save(appointment));
    }

    public TimeslotAdminView decideTimeslot(String id, String decision, List<String> serviceCodes) {
        ObjectId objectId = parseId(id);
        Timeslot timeslot = timeslotRepository.findById(objectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Timeslot not found"));
        if (timeslot.getStatus() != Timeslot.TimeslotStatus.PROPOSED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only proposed timeslots can be reviewed");
        }
        Timeslot.TimeslotStatus newStatus = parseTimeslotStatus(decision);
        if (newStatus != Timeslot.TimeslotStatus.ACCEPTED && newStatus != Timeslot.TimeslotStatus.REJECTED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Decision must be ACCEPTED or REJECTED");
        }
        if (serviceCodes != null) {
            if (newStatus != Timeslot.TimeslotStatus.ACCEPTED) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Services can only be changed on approval");
            }
            timeslot.setServicesToProvide(resolveServices(serviceCodes));
        }
        timeslot.setStatus(newStatus);
        return toAdminDto(timeslotRepository.save(timeslot));
    }

    public TimeslotAdminView updateProposedTimeslot(String id, UpdateAdminTimeslotDto changes) {
        ObjectId objectId = parseId(id);
        Timeslot timeslot = timeslotRepository.findById(objectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Timeslot not found"));
        if (timeslot.getStatus() != Timeslot.TimeslotStatus.PROPOSED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only proposed timeslots can be updated");
        }
        validateAppointmentWindow(changes.startDateTime(), changes.endDateTime());
        List<ServiceType> services = resolveServices(changes.serviceCodes());
        timeslot.setStartDateTime(changes.startDateTime());
        timeslot.setEndDateTime(changes.endDateTime());
        timeslot.setServicesToProvide(services);
        return toAdminDto(timeslotRepository.save(timeslot));
    }

    private List<ServiceType> resolveServices(List<String> codes) {
        List<String> serviceCodes = normalizeServiceCodes(codes);
        List<ServiceType> services = applicationDataService.getServiceTypes().stream()
                .filter(service -> serviceCodes.contains(service.getCode())).toList();
        if (services.size() != serviceCodes.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown service code");
        }
        return services;
    }

    private Therapist requireEligibleTherapist(
            String subject, List<String> serviceCodes, LocalDateTime start, LocalDateTime end) {
        if (subject == null || subject.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A therapist must be selected");
        }
        List<AdminTherapistOptionDto> eligible = eligibleTherapists(serviceCodes, start, end);
        if (eligible.stream().noneMatch(option -> option.subject().equals(subject))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Selected therapist lacks approved availability for every requested service or has a conflicting appointment");
        }
        return therapistRepository.findBySubject(subject)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Therapist not found"));
    }

    private boolean hasConflict(String therapistSubject, LocalDateTime start, LocalDateTime end) {
        return !appointmentsRepository.findOverlappingAcceptedAppointments(therapistSubject, start, end).isEmpty();
    }

    private Appointment findAppointment(String id) {
        return appointmentsRepository.findById(parseId(id))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found"));
    }

    private Appointment findClientAppointment(String id, String subject) {
        Appointment appointment = findAppointment(id);
        if (!Objects.equals(subject, appointment.getClientSubject())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found");
        }
        return appointment;
    }

    private ObjectId parseId(String id) {
        try {
            return new ObjectId(id);
        } catch (RuntimeException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found");
        }
    }

    private PageRequest pageable(int page, int size) {
        return PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 100),
                Sort.by(Sort.Direction.ASC, "startDateTime")
                        .and(Sort.by(Sort.Direction.ASC, "id")));
    }

    private Appointment.AppointmentStatus parseAppointmentStatus(String value) {
        try {
            return Appointment.AppointmentStatus.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (RuntimeException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid appointment status");
        }
    }

    private Timeslot.TimeslotStatus parseTimeslotStatus(String value) {
        try {
            return Timeslot.TimeslotStatus.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (RuntimeException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid timeslot status");
        }
    }

    private List<String> normalizeServiceCodes(List<String> codes) {
        if (codes == null || codes.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one service is required");
        }
        List<String> normalized = codes.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(code -> !code.isBlank())
                .distinct()
                .toList();
        if (normalized.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one service is required");
        return normalized;
    }

    private void validateAppointmentWindow(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null || !end.isAfter(start)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "End time must be after start time");
        }
    }

    private AdminAppointmentDto toAdminDto(Appointment appointment) {
        Therapist therapist = appointment.getTherapist();
        return new AdminAppointmentDto(
                appointment.getId() == null ? null : appointment.getId().toHexString(),
                clientName(appointment.getRequestedBy()), clientEmail(appointment.getRequestedBy()), clientPhone(appointment.getRequestedBy()),
                appointment.getRequestedServiceCodes() == null ? List.of() : appointment.getRequestedServiceCodes(),
                appointment.getStartDateTime(), appointment.getEndDateTime(),
                therapist == null ? null : therapist.getSubject(), therapist == null ? null : therapistName(therapist),
                appointment.getComments(), appointment.getSource() == null ? null : appointment.getSource().name(),
                appointment.getStatus() == null ? null : appointment.getStatus().name());
    }

    private TimeslotAdminView toAdminDto(Timeslot timeslot) {
        Therapist therapist = timeslot.getTherapist();
        List<String> serviceCodes = timeslot.getServicesToProvide() == null ? List.of()
                : timeslot.getServicesToProvide().stream().map(ServiceType::getCode).filter(Objects::nonNull).toList();
        return new TimeslotAdminView(
                timeslot.getId() == null ? null : timeslot.getId().toHexString(),
                therapist == null ? null : therapist.getSubject(), therapist == null ? null : therapistName(therapist),
                serviceCodes, timeslot.getStartDateTime(), timeslot.getEndDateTime(),
                timeslot.getStatus() == null ? null : timeslot.getStatus().name());
    }

    private String therapistName(Therapist therapist) {
        return ((therapist.getFirstName() == null ? "" : therapist.getFirstName().trim()) + " "
                + (therapist.getLastName() == null ? "" : therapist.getLastName().trim())).trim();
    }

    private String clientName(Jwt jwt) {
        String name = jwt.getClaimAsString("name");
        if (name != null && !name.isBlank()) return name;
        return ((jwt.getClaimAsString("given_name") == null ? "" : jwt.getClaimAsString("given_name")) + " "
                + (jwt.getClaimAsString("family_name") == null ? "" : jwt.getClaimAsString("family_name"))).trim();
    }

    private String clientName(Client client) {
        if (client == null) return null;
        return String.join(" ", client.getFirstName() == null ? "" : client.getFirstName(),
                client.getLastName() == null ? "" : client.getLastName()).trim();
    }

    private String clientEmail(Client client) { return client == null ? null : client.getEmailAddress(); }

    private String clientPhone(Client client) { return client == null ? null : client.getContactPhoneNumber(); }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
