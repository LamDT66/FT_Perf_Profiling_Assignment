package com.example.perfproject.service;

import com.example.perfproject.dto.AuthorResponse;
import com.example.perfproject.dto.BookResponse;
import com.example.perfproject.model.Author;
import com.example.perfproject.repository.AuthorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StopWatch;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthorService {

    private final AuthorRepository authorRepository;

    /**
     * BAD VERSION:
     * This method intentionally causes N+1 query problem.
     * 1 query loads all authors.
     * Then N extra queries load books for each author because books is LAZY.
     */
    @Transactional(readOnly = true)
    public List<AuthorResponse> getAuthorsWithBooksBad() {
        StopWatch stopWatch = new StopWatch();
        stopWatch.start();

        List<Author> authors = authorRepository.findAll();

        List<AuthorResponse> result = authors.stream()
                .map(this::toAuthorResponse)
                .toList();

        stopWatch.stop();
        System.out.println("BAD API execution time: " + stopWatch.getTotalTimeMillis() + " ms");

        return result;
    }

    /**
     * GOOD VERSION:
     * This method uses JOIN FETCH to load authors and books in one query.
     */
    @Transactional(readOnly = true)
    public List<AuthorResponse> getAuthorsWithBooksGood() {
        StopWatch stopWatch = new StopWatch();
        stopWatch.start();

        List<Author> authors = authorRepository.findAllWithBooks();

        List<AuthorResponse> result = authors.stream()
                .map(this::toAuthorResponse)
                .toList();

        stopWatch.stop();
        System.out.println("GOOD API execution time: " + stopWatch.getTotalTimeMillis() + " ms");

        return result;
    }

    private AuthorResponse toAuthorResponse(Author author) {
        return new AuthorResponse(
                author.getId(),
                author.getName(),
                author.getBooks().stream()
                        .map(book -> new BookResponse(
                                book.getId(),
                                book.getTitle(),
                                book.getPublicationYear()
                        ))
                        .toList()
        );
    }
}
