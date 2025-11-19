package com.projectfinal.mod1.application.dto;

import java.time.LocalDate;

public record PersonResponse(
        Long id,
        String fullName,
        LocalDate birthDate,
        boolean active
) {}
