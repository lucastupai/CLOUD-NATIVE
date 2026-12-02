package cl.duoc.vidasalud.catalog.service;

import cl.duoc.vidasalud.catalog.domain.Box;
import cl.duoc.vidasalud.catalog.domain.event.BoxReservedEvent;
import cl.duoc.vidasalud.catalog.exception.NoSlotsAvailableException;
import cl.duoc.vidasalud.catalog.repository.BoxRepository;
import cl.duoc.vidasalud.catalog.repository.MedicalServiceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CatalogServiceTest {
    @Mock MedicalServiceRepository serviceRepository;
    @Mock BoxRepository boxRepository;
    @Mock ApplicationEventPublisher domainEventPublisher;
    @InjectMocks CatalogService service;

    @Test
    void rejectsReservationWithoutSlots() {
        Box box = new Box();
        box.setName("Box 01");
        box.setServiceId(1L);
        box.setAvailableSlots(0);
        box.setActive(true);
        when(boxRepository.findById(1L)).thenReturn(Optional.of(box));

        assertThatThrownBy(() -> service.reserveBox(1L))
                .isInstanceOf(NoSlotsAvailableException.class);
    }

    @Test
    void decrementsSlotsAndPublishesDomainEventWhenReserving() {
        Box box = new Box();
        box.setName("Box 01");
        box.setServiceId(1L);
        box.setAvailableSlots(5);
        box.setActive(true);
        when(boxRepository.findById(1L)).thenReturn(Optional.of(box));
        when(boxRepository.save(any(Box.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.reserveBox(1L);

        assertThat(response.availableSlots()).isEqualTo(4);
        verify(domainEventPublisher).publishEvent(any(BoxReservedEvent.class));
    }
}
