package cl.duoc.vidasalud.appointments.service;

import cl.duoc.vidasalud.appointments.client.CatalogClient;
import cl.duoc.vidasalud.appointments.domain.Appointment;
import cl.duoc.vidasalud.appointments.domain.AppointmentStatus;
import cl.duoc.vidasalud.appointments.domain.event.AppointmentCreatedEvent;
import cl.duoc.vidasalud.appointments.domain.event.AppointmentStatusChangedEvent;
import cl.duoc.vidasalud.appointments.dto.AppointmentCreateRequest;
import cl.duoc.vidasalud.appointments.dto.StatusUpdateRequest;
import cl.duoc.vidasalud.appointments.exception.InvalidStatusTransitionException;
import cl.duoc.vidasalud.appointments.repository.AppointmentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.OffsetDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {
    @Mock AppointmentRepository repository;
    @Mock CatalogClient catalogClient;
    @Mock ApplicationEventPublisher domainEventPublisher;
    @InjectMocks AppointmentService service;

    @Test
    void rejectsInvalidTransition() {
        Appointment item = appointment(AppointmentStatus.SOLICITADA);
        when(repository.findById(1L)).thenReturn(Optional.of(item));

        assertThatThrownBy(() -> service.updateStatus(1L, new StatusUpdateRequest(AppointmentStatus.EN_ATENCION, null)))
                .isInstanceOf(InvalidStatusTransitionException.class);
    }

    @Test
    void reservesBoxAndEmitsDomainEventWhenConfirming() {
        Appointment item = appointment(AppointmentStatus.SOLICITADA);
        when(repository.findById(1L)).thenReturn(Optional.of(item));
        when(repository.save(any(Appointment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.updateStatus(1L, new StatusUpdateRequest(AppointmentStatus.CONFIRMADA, 5L));

        verify(catalogClient).reserveBox(5L);
        verify(domainEventPublisher).publishEvent(any(AppointmentStatusChangedEvent.class));
    }

    @Test
    void emitsDomainEventWhenCreatingAppointment() {
        when(repository.save(any(Appointment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.create(new AppointmentCreateRequest(
                "patient-1", "Paciente Demo", "paciente@vidasalud.cl", 1L, OffsetDateTime.now().plusDays(1)
        ));

        verify(domainEventPublisher).publishEvent(any(AppointmentCreatedEvent.class));
    }

    private Appointment appointment(AppointmentStatus status) {
        Appointment item = new Appointment();
        item.setPatientId("patient-1");
        item.setPatientName("Paciente Demo");
        item.setPatientEmail("paciente@vidasalud.cl");
        item.setServiceId(1L);
        boxOrNull(item, status);
        item.setScheduledAt(OffsetDateTime.now().plusDays(1));
        item.setStatus(status);
        return item;
    }

    private void boxOrNull(Appointment item, AppointmentStatus status) {
        if (status != AppointmentStatus.SOLICITADA) {
            item.setBoxId(1L);
        }
    }
}
