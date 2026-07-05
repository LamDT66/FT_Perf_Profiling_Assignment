package com.example.perfproject.config;

import com.example.perfproject.model.Author;
import com.example.perfproject.model.Book;
import com.example.perfproject.repository.AuthorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final AuthorRepository authorRepository;

    @Override
    @Transactional
    public void run(String... args) {
        if (authorRepository.count() > 0) {
            return;
        }

        int authorCount = 100;
        int booksPerAuthor = 10;

        for (int i = 1; i <= authorCount; i++) {
            Author author = new Author("Author " + i);

            for (int j = 1; j <= booksPerAuthor; j++) {
                int publicationYear = 2000 + (j % 25);
                Book book = new Book("Book " + i + "-" + j, publicationYear);
                author.addBook(book);
            }

            authorRepository.save(author);
        }

        System.out.println("Seeded " + authorCount + " authors and " + (authorCount * booksPerAuthor) + " books.");
    }
}
