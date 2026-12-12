package com.cityblock.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreatePlayerDTO(
    @NotBlank
    @Size(max = 20)
    String nickname
) {}