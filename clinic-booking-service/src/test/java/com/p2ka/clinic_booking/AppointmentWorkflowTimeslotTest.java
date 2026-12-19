package com.p2ka.clinic_booking;

import com.p2ka.clinic_booking.model.ServiceType;
import com.p2ka.clinic_booking.model.Timeslot;
import com.p2ka.clinic_booking.repository.AppointmentsRepository;
import com.p2ka.clinic_booking.repository.TherapistRepository;
import com.p2ka.clinic_booking.repository.TimeslotRepository;
import com.p2ka.clinic_booking.service.ApplicationDataService;
import com.p2ka.clinic_booking.service.AppointmentWorkflowService;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AppointmentWorkflowTimeslotTest {
    private final TimeslotRepository slots = mock(TimeslotRepository.class);
    private final ApplicationDataService data = mock(ApplicationDataService.class);
    private final AppointmentWorkflowService workflow = new AppointmentWorkflowService(
            mock(AppointmentsRepository.class), slots, mock(TherapistRepository.class), data);
    private final ObjectId id = new ObjectId();
    private final Timeslot slot = new Timeslot();
    private final ServiceType first = ServiceType.builder().code("FIRST").build();
    private final ServiceType second = ServiceType.builder().code("SECOND").build();

    @BeforeEach
    void setUp() {
        slot.setId(id);
        slot.setStatus(Timeslot.TimeslotStatus.PROPOSED);
        slot.setServicesToProvide(List.of(first));
        when(slots.findById(id)).thenReturn(Optional.of(slot));
        when(slots.save(slot)).thenReturn(slot);
        when(data.getServiceTypes()).thenReturn(List.of(first, second));
    }

    @Test
    void approvalSavesSelectedServices() {
        var result = workflow.decideTimeslot(id.toHexString(), "ACCEPTED", List.of("SECOND"));
        assertEquals("ACCEPTED", result.status());
        assertEquals(List.of("SECOND"), result.serviceCodes());
        verify(slots).save(slot);
    }

    @Test
    void approvalWithoutChangesPreservesServices() {
        var result = workflow.decideTimeslot(id.toHexString(), "ACCEPTED", null);
        assertEquals(List.of("FIRST"), result.serviceCodes());
    }

    @Test
    void approvalNormalizesAndDeduplicatesServiceCodes() {
        var result = workflow.decideTimeslot(id.toHexString(), "ACCEPTED", List.of(" SECOND ", "SECOND"));
        assertEquals(List.of("SECOND"), result.serviceCodes());
    }

    @Test
    void rejectionPreservesProposedServices() {
        var result = workflow.decideTimeslot(id.toHexString(), "REJECTED", null);
        assertEquals("REJECTED", result.status());
        assertEquals(List.of("FIRST"), result.serviceCodes());
    }

    @Test
    void invalidDecisionDoesNotSave() {
        var error = assertThrows(ResponseStatusException.class,
                () -> workflow.decideTimeslot(id.toHexString(), "PROPOSED", null));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(slots, never()).save(any());
    }

    @Test
    void invalidServicesLeaveProposalUnchanged() {
        for (var codes : List.of(List.<String>of(), List.of(" "), List.of("FIRST", "UNKNOWN"))) {
            var error = assertThrows(ResponseStatusException.class,
                    () -> workflow.decideTimeslot(id.toHexString(), "ACCEPTED", codes));
            assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        }
        assertEquals(Timeslot.TimeslotStatus.PROPOSED, slot.getStatus());
        assertEquals(List.of(first), slot.getServicesToProvide());
        verify(slots, never()).save(any());
    }

    @Test
    void rejectionCannotChangeServices() {
        assertThrows(ResponseStatusException.class,
                () -> workflow.decideTimeslot(id.toHexString(), "REJECTED", List.of("SECOND")));
        verify(slots, never()).save(any());
    }

    @Test
    void reviewedSlotsCannotBeApprovedAgain() {
        slot.setStatus(Timeslot.TimeslotStatus.ACCEPTED);
        var error = assertThrows(ResponseStatusException.class,
                () -> workflow.decideTimeslot(id.toHexString(), "ACCEPTED", List.of("SECOND")));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(slots, never()).save(any());
    }
}
