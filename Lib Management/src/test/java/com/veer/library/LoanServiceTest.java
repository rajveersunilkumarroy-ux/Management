package com.veer.library;

import com.veer.library.entity.Book;
import com.veer.library.entity.Loan;
import com.veer.library.entity.LoanStatus;
import com.veer.library.entity.Member;
import com.veer.library.exception.BusinessRuleException;
import com.veer.library.repository.BookRepository;
import com.veer.library.repository.LoanRepository;
import com.veer.library.service.BookService;
import com.veer.library.service.LoanService;
import com.veer.library.service.MemberService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for LoanService. No database, no Spring: the repositories are "mocks"
 * (fake objects from Mockito) so we test ONLY the rules inside LoanService.
 */
@ExtendWith(MockitoExtension.class)
class LoanServiceTest {

    @Mock LoanRepository loanRepository;
    @Mock BookRepository bookRepository;
    @Mock BookService bookService;
    @Mock MemberService memberService;

    LoanService loanService;
    Member member;
    Book book;

    @BeforeEach
    void setUp() {
        loanService = new LoanService(loanRepository, bookRepository, bookService, memberService);
        member = new Member("Aarav", "aarav@example.com", "9876543210");
        member.setId(1L);
        book = new Book("Clean Code", "Robert C. Martin", "111", 2);
        book.setId(10L);
    }

    @Test
    void borrowTakesOneCopyAndSetsDueDateIn14Days() {
        when(memberService.getById(1L)).thenReturn(member);
        when(bookService.getById(10L)).thenReturn(book);
        when(loanRepository.save(any(Loan.class))).thenAnswer(call -> call.getArgument(0));

        Loan loan = loanService.borrow(1L, 10L);

        assertEquals(1, book.getAvailableCopies());
        assertEquals(LoanStatus.BORROWED, loan.getStatus());
        assertEquals(LocalDate.now().plusDays(14), loan.getDueDate());
    }

    @Test
    void cannotBorrowWhenNoCopiesLeft() {
        book.setAvailableCopies(0);
        when(memberService.getById(1L)).thenReturn(member);
        when(bookService.getById(10L)).thenReturn(book);

        assertThrows(BusinessRuleException.class, () -> loanService.borrow(1L, 10L));
        verify(loanRepository, never()).save(any());
    }

    @Test
    void cannotBorrowMoreThanThreeBooks() {
        when(memberService.getById(1L)).thenReturn(member);
        when(bookService.getById(10L)).thenReturn(book);
        when(loanRepository.countByMemberIdAndStatus(1L, LoanStatus.BORROWED)).thenReturn(3L);

        assertThrows(BusinessRuleException.class, () -> loanService.borrow(1L, 10L));
    }

    @Test
    void returnPutsCopyBackAndChargesFineWhenLate() {
        book.setAvailableCopies(1);
        Loan loan = new Loan();
        loan.setId(5L);
        loan.setBook(book);
        loan.setMember(member);
        loan.setStatus(LoanStatus.BORROWED);
        loan.setDueDate(LocalDate.now().minusDays(3)); // 3 days late
        when(loanRepository.findById(5L)).thenReturn(Optional.of(loan));
        when(loanRepository.save(any(Loan.class))).thenAnswer(call -> call.getArgument(0));

        Loan returned = loanService.returnBook(5L);

        assertEquals(LoanStatus.RETURNED, returned.getStatus());
        assertEquals(30, returned.getFine());
        assertEquals(2, book.getAvailableCopies());
    }

    @Test
    void cannotReturnTheSameLoanTwice() {
        Loan loan = new Loan();
        loan.setStatus(LoanStatus.RETURNED);
        when(loanRepository.findById(5L)).thenReturn(Optional.of(loan));

        assertThrows(BusinessRuleException.class, () -> loanService.returnBook(5L));
    }

    @Test
    void fineIsZeroWhenReturnedOnTimeOrEarly() {
        LocalDate due = LocalDate.of(2026, 1, 15);
        assertEquals(0, LoanService.calculateFine(due, LocalDate.of(2026, 1, 10)));
        assertEquals(0, LoanService.calculateFine(due, due));
        assertEquals(50, LoanService.calculateFine(due, LocalDate.of(2026, 1, 20)));
    }
}
