package com.example.perfproject.controller;

import com.example.perfproject.dto.BookResponse;
import com.example.perfproject.service.BookService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/books")
@RequiredArgsConstructor
public class BookController {

    private final BookService bookService;

    @GetMapping("/by-author/{authorId}")
    public List<BookResponse> getBooksByAuthor(@PathVariable Long authorId) {
        return bookService.getBooksByAuthorId(authorId);
    }

    @GetMapping("/by-year/{publicationYear}")
    public List<BookResponse> getBooksByPublicationYear(@PathVariable int publicationYear) {
        return bookService.getBooksByPublicationYear(publicationYear);
    }
}
