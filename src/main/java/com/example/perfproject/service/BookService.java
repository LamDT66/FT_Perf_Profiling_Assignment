package com.example.perfproject.service;

import com.example.perfproject.dto.BookResponse;
import com.example.perfproject.repository.BookRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BookService {

    private final BookRepository bookRepository;

    @Transactional(readOnly = true)
    public List<BookResponse> getBooksByAuthorId(Long authorId) {
        return bookRepository.findByAuthorId(authorId)
                .stream()
                .map(book -> new BookResponse(book.getId(), book.getTitle(), book.getPublicationYear()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BookResponse> getBooksByPublicationYear(int publicationYear) {
        return bookRepository.findByPublicationYear(publicationYear)
                .stream()
                .map(book -> new BookResponse(book.getId(), book.getTitle(), book.getPublicationYear()))
                .toList();
    }
}
