package com.projectfinal.mod1.infrastructure.repository;

import com.projectfinal.mod1.domain.Person;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PersonRepository extends JpaRepository<Person, Long> {

    Page<Person> findByActiveTrue(Pageable pageable);
}
