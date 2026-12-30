package com.veer.library.controller;

import com.veer.library.dto.BorrowRequest;
import com.veer.library.entity.Loan;
import com.veer.library.entity.LoanStatus;
import com.veer.library.service.LoanService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/loans")
public class LoanController {

    private final LoanService loanService;

    public LoanController(LoanService loanService) {
        this.loanService = loanService;
    }

    // POST /api/loans/borrow   body: {"memberId": 1, "bookId": 2}
    @PostMapping("/borrow")
    public ResponseEntity<Loan> borrow(@Valid @RequestBody BorrowRequest request) {
        Loan loan = loanService.borrow(request.getMemberId(), request.getBookId());
        return ResponseEntity.status(HttpStatus.CREATED).body(loan);
    }

    // PUT /api/loans/5/return
    @PutMapping("/{id}/return")
    public Loan returnBook(@PathVariable Long id) {
        return loanService.returnBook(id);
    }

    // GET /api/loans  or  GET /api/loans?status=BORROWED
    @GetMapping
    public List<Loan> getAll(@RequestParam(required = false) LoanStatus status) {
        return loanService.getAll(status);
    }

    // GET /api/loans/overdue -> books not returned after the due date
    @GetMapping("/overdue")
    public List<Loan> getOverdue() {
        return loanService.getOverdue();
    }
}
