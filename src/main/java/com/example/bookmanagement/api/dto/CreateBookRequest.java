package com.example.bookmanagement.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateBookRequest(
        @NotBlank @Size(max = 500) String title,
        @NotBlank @Size(max = 255) String author,
        @NotBlank String publishedDate
) {}
