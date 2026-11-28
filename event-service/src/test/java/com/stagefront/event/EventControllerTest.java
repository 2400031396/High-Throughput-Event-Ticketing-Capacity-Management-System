package com.stagefront.event;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.stagefront.security.JwtUtil;

class EventControllerTest {

    private EventRepository eventRepository;
    private EventController eventController;
    private String token;

    @BeforeEach
    void setUp() {
        eventRepository = mock(EventRepository.class);
        eventController = new EventController(eventRepository);
        token = "Bearer " + JwtUtil.create("TestUser");
    }

    private Event createEvent() {
        return new Event(
                "Music Concert",
                "Vijayawada",
                LocalDateTime.now().plusDays(5),
                100
        );
    }

    @Test
    void testHealth() {
        assertEquals(
                "Event Service is running",
                eventController.health()
        );
    }

    @Test
    void testListEvents() {
        Event event = createEvent();

        when(eventRepository.findAll())
                .thenReturn(List.of(event));

        List<EventController.EventView> result =
                eventController.list();

        assertEquals(1, result.size());
        assertEquals("Music Concert", result.get(0).name());
        assertEquals(100, result.get(0).availableSeats());
    }

    @Test
    void testGetEvent() {
        Event event = createEvent();

        when(eventRepository.findById(1L))
                .thenReturn(Optional.of(event));

        EventController.EventView result =
                eventController.get(1L);

        assertEquals("Music Concert", result.name());
        assertEquals("Vijayawada", result.venue());
    }

    @Test
    void testGetEventNotFound() {
        when(eventRepository.findById(1L))
                .thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> eventController.get(1L)
        );

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void testCreateEvent() {
        EventController.EventInput input =
                new EventController.EventInput(
                        "Music Concert",
                        "Vijayawada",
                        LocalDateTime.now().plusDays(5),
                        100,
                        500.0
                );

        when(eventRepository.save(any(Event.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        EventController.EventView result =
                eventController.create(token, input);

        assertEquals("Music Concert", result.name());
        assertEquals(100, result.totalSeats());
        assertEquals(100, result.availableSeats());

        verify(eventRepository).save(any(Event.class));
    }

    @Test
    void testCreateEventWithInvalidDetails() {
        EventController.EventInput input =
                new EventController.EventInput(
                        "",
                        "Vijayawada",
                        LocalDateTime.now(),
                        100,
                        500.0
                );

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> eventController.create(token, input)
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void testCreateEventWithoutToken() {
        EventController.EventInput input =
                new EventController.EventInput(
                        "Music Concert",
                        "Vijayawada",
                        LocalDateTime.now(),
                        100,
                        500.0
                );

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> eventController.create(null, input)
        );

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }

    @Test
    void testReserveSeats() {
        Event event = createEvent();

        when(eventRepository.findById(1L))
                .thenReturn(Optional.of(event));

        when(eventRepository.save(any(Event.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        EventController.EventView result =
                eventController.reserve(token, 1L, 10);

        assertEquals(90, result.availableSeats());
    }

    @Test
    void testReserveMoreSeatsThanAvailable() {
        Event event = createEvent();

        when(eventRepository.findById(1L))
                .thenReturn(Optional.of(event));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> eventController.reserve(token, 1L, 150)
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(eventRepository, never()).save(any(Event.class));
    }

    @Test
    void testReserveInvalidSeats() {
        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> eventController.reserve(token, 1L, 0)
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void testReleaseSeats() {
        Event event = createEvent();
        event.setAvailableSeats(80);

        when(eventRepository.findById(1L))
                .thenReturn(Optional.of(event));

        when(eventRepository.save(any(Event.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        EventController.EventView result =
                eventController.release(token, 1L, 10);

        assertEquals(90, result.availableSeats());
    }

    @Test
    void testReleaseMoreSeatsThanBooked() {
        Event event = createEvent();

        when(eventRepository.findById(1L))
                .thenReturn(Optional.of(event));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> eventController.release(token, 1L, 10)
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void testDeleteEvent() {
        when(eventRepository.existsById(1L))
                .thenReturn(true);

        assertDoesNotThrow(
                () -> eventController.delete(token, 1L)
        );

        verify(eventRepository).deleteById(1L);
    }

    @Test
    void testDeleteEventNotFound() {
        when(eventRepository.existsById(1L))
                .thenReturn(false);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> eventController.delete(token, 1L)
        );

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }
}
