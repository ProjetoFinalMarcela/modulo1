package com.projectfinal.mod1.application.service;

import com.projectfinal.mod1.application.dto.PersonRequest;
import com.projectfinal.mod1.application.dto.PersonResponse;
import com.projectfinal.mod1.domain.Person;
import com.projectfinal.mod1.infrastructure.exception.PersonNotFoundException;
import com.projectfinal.mod1.infrastructure.repository.PersonRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PersonService {

    private final PersonRepository personRepository;

    public Page<PersonResponse> listActive(int page) {
        Pageable pageable = PageRequest.of(page, 10, Sort.by("id").ascending());
        Page<Person> result = personRepository.findByActiveTrue(pageable);

        return result.map(this::toResponse);
    }

    public PersonResponse create(PersonRequest request) {
        Person person = Person.builder()
                .fullName(request.fullName())
                .birthDate(request.birthDate())
                .active(true)
                .build();

        Person saved = personRepository.save(person);
        return toResponse(saved);
    }

    public PersonResponse update(Long id, PersonRequest request) {
        Person person = personRepository.findById(id)
                .orElseThrow(() -> new PersonNotFoundException(id));

        person.setFullName(request.fullName());
        person.setBirthDate(request.birthDate());

        Person updated = personRepository.save(person);
        return toResponse(updated);
    }

    public void delete(Long id) {
        Person person = personRepository.findById(id)
                .orElseThrow(() -> new PersonNotFoundException(id));

        person.setActive(false);
        personRepository.save(person);
    }

    private PersonResponse toResponse(Person entity) {
        return new PersonResponse(
                entity.getId(),
                entity.getFullName(),
                entity.getBirthDate(),
                entity.isActive()
        );
    }
}
