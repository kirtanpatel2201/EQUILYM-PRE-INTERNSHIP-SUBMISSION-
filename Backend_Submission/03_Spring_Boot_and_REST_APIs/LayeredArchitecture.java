package com.caretrack.springboot;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Repository;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Topic: Layered Architecture
 * Sub-topics: Controller, Service, Repository, DTO, constructor injection
 * Reference: https://spring.io/guides/tutorials/rest/
 * Duration: 2 Days
 *
 * Layer flow:
 *   HTTP Request -> Controller (DTO) -> Service (business rules) -> Repository (persistence)
 */
public class LayeredArchitecture {

    // Internal domain model
    public record DoctorEntity(Long id, String fullName, String specialization, double fee) {
    }

    // Request / Response DTOs decouple API payloads from internal storage models
    public record CreateDoctorRequest(String fullName, String specialization, double fee) {
    }

    public record DoctorResponse(Long id, String fullName, String specialization, double fee) {
    }

    // 1. REPOSITORY LAYER: handles data storage only
    @Repository
    public static class DoctorRepository {
        private final Map<Long, DoctorEntity> data = new ConcurrentHashMap<>();
        private final AtomicLong ids = new AtomicLong(1);

        public DoctorEntity save(String fullName, String specialization, double fee) {
            long id = ids.getAndIncrement();
            DoctorEntity entity = new DoctorEntity(id, fullName, specialization, fee);
            data.put(id, entity);
            return entity;
        }

        public List<DoctorEntity> findAll() {
            return List.copyOf(data.values());
        }

        public Optional<DoctorEntity> findById(Long id) {
            return Optional.ofNullable(data.get(id));
        }
    }

    // 2. SERVICE LAYER: applies business rules and maps Entity <-> DTO
    @Service
    public static class DoctorService {
        private final DoctorRepository doctorRepository;

        // Constructor injection guarantees required dependencies are non-null and testable
        public DoctorService(DoctorRepository doctorRepository) {
            this.doctorRepository = doctorRepository;
        }

        public DoctorResponse register(CreateDoctorRequest request) {
            if (request.fee() < 0) {
                throw new IllegalArgumentException("Consultation fee cannot be negative");
            }
            DoctorEntity saved = doctorRepository.save(
                    request.fullName().trim(),
                    request.specialization().trim(),
                    request.fee());
            return toResponse(saved);
        }

        public List<DoctorResponse> listAll() {
            return doctorRepository.findAll().stream().map(this::toResponse).toList();
        }

        public Optional<DoctorResponse> findById(Long id) {
            return doctorRepository.findById(id).map(this::toResponse);
        }

        private DoctorResponse toResponse(DoctorEntity entity) {
            return new DoctorResponse(
                    entity.id(), entity.fullName(), entity.specialization(), entity.fee());
        }
    }

    // 3. CONTROLLER LAYER: handles HTTP routing, status codes, and delegates work to service
    @RestController
    @RequestMapping("/api/v1/doctors")
    public static class DoctorController {
        private final DoctorService doctorService;

        public DoctorController(DoctorService doctorService) {
            this.doctorService = doctorService;
        }

        @PostMapping
        public ResponseEntity<DoctorResponse> create(@RequestBody CreateDoctorRequest request) {
            return ResponseEntity.status(HttpStatus.CREATED).body(doctorService.register(request));
        }

        @GetMapping
        public ResponseEntity<List<DoctorResponse>> list() {
            return ResponseEntity.ok(doctorService.listAll());
        }

        @GetMapping("/{id}")
        public ResponseEntity<DoctorResponse> getById(@PathVariable Long id) {
            return doctorService.findById(id)
                    .map(ResponseEntity::ok)
                    .orElseGet(() -> ResponseEntity.notFound().build());
        }
    }
}
