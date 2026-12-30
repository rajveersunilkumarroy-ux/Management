package com.veer.library.service;

import com.veer.library.dto.BookRequest;
import com.veer.library.entity.Book;
import com.veer.library.exception.BusinessRuleException;
import com.veer.library.exception.ResourceNotFoundException;
import com.veer.library.repository.BookRepository;
import com.veer.library.repository.LoanRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Business logic for books. Controller calls this, this calls the repository.
 * Rule of thumb: controller = HTTP stuff, service = rules, repository = database.
 */
@Service
public class BookService {

    private final BookRepository bookRepository;
    private final LoanRepository loanRepository;

    // Constructor injection: Spring passes in the repository objects for us
    public BookService(BookRepository bookRepository, LoanRepository loanRepository) {
        this.bookRepository = bookRepository;
        this.loanRepository = loanRepository;
    }

    public List<Book> getAll(String search) {
        if (search == null || search.isBlank()) {
            return bookRepository.findAll();
        }
        // search in title first, if nothing found then search in author
        List<Book> byTitle = bookRepository.findByTitleContainingIgnoreCase(search);
        if (!byTitle.isEmpty()) {
            return byTitle;
        }
        return bookRepository.findByAuthorContainingIgnoreCase(search);
    }

    public Book getById(Long id) {
        return bookRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Book not found with id " + id));
    }

    public Book create(BookRequest request) {
        if (bookRepository.existsByIsbn(request.getIsbn())) {
            throw new BusinessRuleException("A book with ISBN " + request.getIsbn() + " already exists");
        }
        Book book = new Book(request.getTitle(), request.getAuthor(), request.getIsbn(), request.getTotalCopies());
        return bookRepository.save(book);
    }

    @Transactional
    public Book update(Long id, BookRequest request) {
        Book book = getById(id);

        // If ISBN is changing, the new one must not belong to another book
        if (!book.getIsbn().equals(request.getIsbn()) && bookRepository.existsByIsbn(request.getIsbn())) {
            throw new BusinessRuleException("A book with ISBN " + request.getIsbn() + " already exists");
        }

        int borrowedNow = book.getTotalCopies() - book.getAvailableCopies();
        if (request.getTotalCopies() < borrowedNow) {
            throw new BusinessRuleException(
                    "Cannot set total copies to " + request.getTotalCopies() + " because " + borrowedNow + " are borrowed");
        }

        book.setTitle(request.getTitle());
        book.setAuthor(request.getAuthor());
        book.setIsbn(request.getIsbn());
        book.setTotalCopies(request.getTotalCopies());
        book.setAvailableCopies(request.getTotalCopies() - borrowedNow);
        return bookRepository.save(book);
    }

    public void delete(Long id) {
        Book book = getById(id);
        if (loanRepository.existsByBookId(id)) {
            throw new BusinessRuleException("Cannot delete '" + book.getTitle() + "' because it has loan history");
        }
        bookRepository.delete(book);
    }
}
