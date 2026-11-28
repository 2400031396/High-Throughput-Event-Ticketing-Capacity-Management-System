package com.stagefront.event;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.stagefront.security.JwtUtil;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventRepository eventRepository;

    public EventController(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    public record EventInput(
            String name,
            String venue,
            LocalDateTime eventDate,
            int totalSeats,
            double price
    ) {}

    public record EventView(
            Long id,
            String name,
            String venue,
            LocalDateTime eventDate,
            int totalSeats,
            int availableSeats,
            double price
    ) {}

    private void auth(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Missing token");
        }

        String token = authHeader.substring(7);

        try {
            JwtUtil.validateAndGetSubject(token);
        } catch (Exception e) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Invalid token");
        }
    }

    private EventView toView(Event event) {
        return new EventView(
                event.getId(),
                event.getName(),
                event.getVenue(),
                event.getEventDate(),
                event.getTotalSeats(),
                event.getAvailableSeats(),
                event.getPrice()
        );
    }

    private void validate(EventInput input) {
        if (input == null
                || input.name() == null
                || input.name().isBlank()
                || input.venue() == null
                || input.venue().isBlank()
                || input.eventDate() == null
                || input.totalSeats() <= 0
                || input.price() < 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid event details");
        }
    }

    @GetMapping
    public List<EventView> list() {
        return eventRepository.findAll()
                .stream()
                .map(this::toView)
                .toList();
    }

    @GetMapping("/{id}")
    public EventView get(@PathVariable Long id) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Event not found"));

        return toView(event);
    }

    @PostMapping
    public EventView create(
            @RequestHeader("Authorization") String authHeader,
            @RequestBody EventInput input) {

        auth(authHeader);
        validate(input);

        Event event = new Event(
                input.name(),
                input.venue(),
                input.eventDate(),
                input.totalSeats(),
                input.price());

        return toView(eventRepository.save(event));
    }

    @PutMapping("/{id}")
    public EventView update(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable Long id,
            @RequestBody EventInput input) {

        auth(authHeader);
        validate(input);

        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Event not found"));

        int bookedSeats = event.getTotalSeats()
                - event.getAvailableSeats();

        if (input.totalSeats() < bookedSeats) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Total seats cannot be less than booked seats");
        }

        event.setName(input.name());
        event.setVenue(input.venue());
        event.setEventDate(input.eventDate());
        event.setTotalSeats(input.totalSeats());
        event.setAvailableSeats(input.totalSeats() - bookedSeats);
        event.setPrice(input.price());

        return toView(eventRepository.save(event));
    }

    @PostMapping("/{id}/reserve")
    public EventView reserve(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable Long id,
            @RequestParam int seats) {

        auth(authHeader);

        if (seats <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Seats must be greater than zero");
        }

        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Event not found"));

        if (event.getAvailableSeats() < seats) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Not enough seats available");
        }

        event.setAvailableSeats(event.getAvailableSeats() - seats);

        return toView(eventRepository.save(event));
    }

    @PostMapping("/{id}/release")
    public EventView release(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable Long id,
            @RequestParam int seats) {

        auth(authHeader);

        if (seats <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Seats must be greater than zero");
        }

        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Event not found"));

        int bookedSeats = event.getTotalSeats()
                - event.getAvailableSeats();

        if (seats > bookedSeats) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot release more seats than booked");
        }

        event.setAvailableSeats(event.getAvailableSeats() + seats);

        return toView(eventRepository.save(event));
    }

    @DeleteMapping("/{id}")
    public void delete(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable Long id) {

        auth(authHeader);

        if (!eventRepository.existsById(id)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Event not found");
        }

        eventRepository.deleteById(id);
    }

    @GetMapping("/health")
    public String health() {
        return "Event Service is running";
    }
}
