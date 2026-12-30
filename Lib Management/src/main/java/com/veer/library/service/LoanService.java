package com.veer.library.service;

import com.veer.library.entity.Book;
import com.veer.library.entity.Loan;
import com.veer.library.entity.LoanStatus;
import com.veer.library.entity.Member;
import com.veer.library.exception.BusinessRuleException;
import com.veer.library.exception.ResourceNotFoundException;
import com.veer.library.repository.BookRepository;
import com.veer.library.repository.LoanRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * The heart of the project: borrowing and returning books.
 * All library rules live here, in one place.
 */
@Service
public class LoanService {

    public static final int MAX_BOOKS_PER_MEMBER = 3;
    public static final int LOAN_DAYS = 14;
    public static final int FINE_PER_DAY = 10; // rupees

    private final LoanRepository loanRepository;
    private final BookRepository bookRepository;
    private final BookService bookService;
    private final MemberService memberService;

    public LoanService(LoanRepository loanRepository, BookRepository bookRepository,
                       BookService bookService, MemberService memberService) {
        this.loanRepository = loanRepository;
        this.bookRepository = bookRepository;
        this.bookService = bookService;
        this.memberService = memberService;
    }

    /**
     * Borrow a book. @Transactional means: either ALL the database changes below happen,
     * or NONE of them do (if anything throws an exception, everything is rolled back).
     */
    @Transactional
    public Loan borrow(Long memberId, Long bookId) {
        Member member = memberService.getById(memberId); // 404 if not found
        Book book = bookService.getById(bookId);         // 404 if not found

        // Rule 1: a copy must be on the shelf
        if (book.getAvailableCopies() <= 0) {
            throw new BusinessRuleException("No copies of '" + book.getTitle() + "' are available right now");
        }

        // Rule 2: a member can hold at most 3 books at a time
        long booksWithMember = loanRepository.countByMemberIdAndStatus(memberId, LoanStatus.BORROWED);
        if (booksWithMember >= MAX_BOOKS_PER_MEMBER) {
            throw new BusinessRuleException(member.getName() + " already has " + MAX_BOOKS_PER_MEMBER + " books. Return one first");
        }

        // Rule 3: can't borrow the same book twice at the same time
        if (loanRepository.existsByMemberIdAndBookIdAndStatus(memberId, bookId, LoanStatus.BORROWED)) {
            throw new BusinessRuleException(member.getName() + " already has a copy of '" + book.getTitle() + "'");
        }

        // All rules passed: take one copy off the shelf and create the loan
        book.setAvailableCopies(book.getAvailableCopies() - 1);
        bookRepository.save(book);

        Loan loan = new Loan();
        loan.setBook(book);
        loan.setMember(member);
        loan.setBorrowDate(LocalDate.now());
        loan.setDueDate(LocalDate.now().plusDays(LOAN_DAYS));
        loan.setStatus(LoanStatus.BORROWED);
        return loanRepository.save(loan);
    }

    /** Return a book: put the copy back on the shelf and work out the fine. */
    @Transactional
    public Loan returnBook(Long loanId) {
        Loan loan = getById(loanId);

        if (loan.getStatus() == LoanStatus.RETURNED) {
            throw new BusinessRuleException("Loan " + loanId + " was already returned");
        }

        LocalDate today = LocalDate.now();
        loan.setReturnDate(today);
        loan.setStatus(LoanStatus.RETURNED);
        loan.setFine(calculateFine(loan.getDueDate(), today));

        Book book = loan.getBook();
        book.setAvailableCopies(book.getAvailableCopies() + 1);
        bookRepository.save(book);

        return loanRepository.save(loan);
    }

    /**
     * Fine = days late x 10 rupees. Returned on or before the due date = no fine.
     * It's a static method with no database calls, so it's very easy to unit test.
     */
    public static long calculateFine(LocalDate dueDate, LocalDate returnDate) {
        long daysLate = ChronoUnit.DAYS.between(dueDate, returnDate);
        if (daysLate <= 0) {
            return 0;
        }
        return daysLate * FINE_PER_DAY;
    }

    public Loan getById(Long id) {
        return loanRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Loan not found with id " + id));
    }

    public List<Loan> getAll(LoanStatus status) {
        if (status == null) {
            return loanRepository.findAll();
        }
        return loanRepository.findByStatus(status);
    }

    public List<Loan> getOverdue() {
        return loanRepository.findOverdue(LocalDate.now());
    }

    public List<Loan> getByMember(Long memberId) {
        memberService.getById(memberId); // 404 if the member doesn't exist
        return loanRepository.findByMemberId(memberId);
    }
}
