package com.projectfinal.mod1.api;

import com.projectfinal.mod1.application.dto.PersonRequest;
import com.projectfinal.mod1.application.dto.PersonResponse;
import com.projectfinal.mod1.application.service.PersonService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/people")
@RequiredArgsConstructor
public class PersonController {

    private final PersonService personService;

    @GetMapping
    public ResponseEntity<Page<PersonResponse>> list(
            @RequestParam(defaultValue = "0") int page
    ) {
        Page<PersonResponse> result = personService.listActive(page);
        return ResponseEntity.ok(result);
    }

    @PostMapping
    public ResponseEntity<PersonResponse> create(
            @Valid @RequestBody PersonRequest request
    ) {
        PersonResponse response = personService.create(request);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<PersonResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody PersonRequest request
    ) {
        PersonResponse response = personService.update(id, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        personService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
