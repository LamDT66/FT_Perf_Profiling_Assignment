package com.example.perfproject.dto;

public record BookResponse(
        Long id,
        String title,
        int publicationYear
) {
}
