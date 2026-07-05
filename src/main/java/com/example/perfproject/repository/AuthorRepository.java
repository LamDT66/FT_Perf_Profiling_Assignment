package com.example.perfproject.repository;

import com.example.perfproject.model.Author;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface AuthorRepository extends JpaRepository<Author, Long> {

    /**
     * Optimized query.
     * LEFT JOIN FETCH loads Author and Book in one query to avoid N+1.
     * DISTINCT avoids duplicate Author objects in the result list.
     */
    @Query("""
            SELECT DISTINCT a
            FROM Author a
            LEFT JOIN FETCH a.books
            """)
    List<Author> findAllWithBooks();
}
