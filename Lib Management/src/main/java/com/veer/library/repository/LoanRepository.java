package com.veer.library.repository;

import com.veer.library.entity.Loan;
import com.veer.library.entity.LoanStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface LoanRepository extends JpaRepository<Loan, Long> {

    // How many books does this member have right now? (used for the "max 3 books" rule)
    long countByMemberIdAndStatus(Long memberId, LoanStatus status);

    // Does this member already have this same book? (no borrowing the same book twice)
    boolean existsByMemberIdAndBookIdAndStatus(Long memberId, Long bookId, LoanStatus status);

    // Has this book ever been borrowed? (we don't delete books that have loan history)
    boolean existsByBookId(Long bookId);

    List<Loan> findByMemberId(Long memberId);

    List<Loan> findByStatus(LoanStatus status);

    // A hand-written JPQL query (JPQL uses class and field names, not table names)
    @Query("SELECT l FROM Loan l WHERE l.status = com.veer.library.entity.LoanStatus.BORROWED AND l.dueDate < :today")
    List<Loan> findOverdue(@Param("today") LocalDate today);
}
