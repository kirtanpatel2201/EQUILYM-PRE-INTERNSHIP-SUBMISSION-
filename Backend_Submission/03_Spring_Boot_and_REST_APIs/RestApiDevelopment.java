package com.caretrack.springboot;

import java.net.URI;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Topic: REST API Development
 * Sub-topics: HTTP methods, response codes, REST controllers, JSON
 * Reference: https://spring.io/guides/gs/rest-service/
 * Duration: 3 Days
 */
@RestController
@RequestMapping("/api/v1/notes")
public class RestApiDevelopment {

    // Record serialized/deserialized automatically as JSON by Jackson
    public record ClinicNote(Long id, String department, String summary, String status) {
    }

    public record StatusUpdate(String status) {
    }

    private final Map<Long, ClinicNote> store = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong(1);

    // GET /api/v1/notes?department=Cardiology -> 200 OK
    @GetMapping
    public ResponseEntity<Collection<ClinicNote>> listNotes(
            @RequestParam(required = false) String department) {
        if (department == null || department.isBlank()) {
            return ResponseEntity.ok(store.values());
        }
        return ResponseEntity.ok(
                store.values().stream()
                        .filter(note -> note.department().equalsIgnoreCase(department))
                        .toList());
    }

    // GET /api/v1/notes/{id} -> 200 OK or 404 Not Found
    @GetMapping("/{id}")
    public ResponseEntity<ClinicNote> getNote(@PathVariable Long id) {
        ClinicNote found = store.get(id);
        return found != null ? ResponseEntity.ok(found) : ResponseEntity.notFound().build();
    }

    // POST /api/v1/notes -> 201 Created + Location header
    @PostMapping
    public ResponseEntity<ClinicNote> createNote(@RequestBody ClinicNote request) {
        long id = sequence.getAndIncrement();
        String status = request.status() != null ? request.status() : "OPEN";
        ClinicNote saved = new ClinicNote(id, request.department(), request.summary(), status);
        store.put(id, saved);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(id)
                .toUri();
        return ResponseEntity.created(location).body(saved);
    }

    // PUT /api/v1/notes/{id} -> 200 OK or 404 Not Found (full replacement)
    @PutMapping("/{id}")
    public ResponseEntity<ClinicNote> replaceNote(
            @PathVariable Long id,
            @RequestBody ClinicNote request) {
        if (!store.containsKey(id)) {
            return ResponseEntity.notFound().build();
        }
        ClinicNote updated = new ClinicNote(id, request.department(), request.summary(), request.status());
        store.put(id, updated);
        return ResponseEntity.ok(updated);
    }

    // PATCH /api/v1/notes/{id}/status -> 200 OK or 404 Not Found (partial update)
    @PatchMapping("/{id}/status")
    public ResponseEntity<ClinicNote> updateStatus(
            @PathVariable Long id,
            @RequestBody StatusUpdate update) {
        ClinicNote existing = store.get(id);
        if (existing == null) {
            return ResponseEntity.notFound().build();
        }
        ClinicNote updated = new ClinicNote(id, existing.department(), existing.summary(), update.status());
        store.put(id, updated);
        return ResponseEntity.ok(updated);
    }

    // DELETE /api/v1/notes/{id} -> 204 No Content or 404 Not Found
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteNote(@PathVariable Long id) {
        return store.remove(id) != null
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }
}
