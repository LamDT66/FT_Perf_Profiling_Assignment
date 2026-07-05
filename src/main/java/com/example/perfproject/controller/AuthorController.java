package com.example.perfproject.controller;

import com.example.perfproject.dto.AuthorResponse;
import com.example.perfproject.service.AuthorService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/authors")
@RequiredArgsConstructor
public class AuthorController {

    private final AuthorService authorService;

    @GetMapping("/bad")
    public List<AuthorResponse> getAuthorsBad() {
        return authorService.getAuthorsWithBooksBad();
    }

    @GetMapping("/good")
    public List<AuthorResponse> getAuthorsGood() {
        return authorService.getAuthorsWithBooksGood();
    }
}
