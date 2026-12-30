package com.veer.library.repository;

import com.veer.library.entity.Book;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * We only write an interface. Spring Data JPA creates the class for us at runtime.
 * JpaRepository already gives: save, findById, findAll, deleteById, count, existsById ...
 * Extra methods below are "derived queries": Spring reads the method NAME and writes the SQL.
 */
public interface BookRepository extends JpaRepository<Book, Long> {

    // SELECT * FROM books WHERE LOWER(title) LIKE LOWER('%text%')
    List<Book> findByTitleContainingIgnoreCase(String title);

    // SELECT * FROM books WHERE LOWER(author) LIKE LOWER('%text%')
    List<Book> findByAuthorContainingIgnoreCase(String author);

    boolean existsByIsbn(String isbn);
}
