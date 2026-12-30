package com.veer.library.dto;

import jakarta.validation.constraints.NotNull;

/** What the client sends to borrow a book: which member, which book. */
public class BorrowRequest {

    @NotNull(message = "memberId is required")
    private Long memberId;

    @NotNull(message = "bookId is required")
    private Long bookId;

    public BorrowRequest() {
    }

    public BorrowRequest(Long memberId, Long bookId) {
        this.memberId = memberId;
        this.bookId = bookId;
    }

    public Long getMemberId() { return memberId; }
    public void setMemberId(Long memberId) { this.memberId = memberId; }

    public Long getBookId() { return bookId; }
    public void setBookId(Long bookId) { this.bookId = bookId; }
}
