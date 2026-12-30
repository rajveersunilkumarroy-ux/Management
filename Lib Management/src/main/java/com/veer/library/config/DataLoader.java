package com.veer.library.config;

import com.veer.library.entity.Book;
import com.veer.library.entity.Member;
import com.veer.library.repository.BookRepository;
import com.veer.library.repository.MemberRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Runs once when the app starts. If the database is empty, it adds a few sample
 * books and members so you can try the APIs straight away.
 */
@Component
public class DataLoader implements CommandLineRunner {

    private final BookRepository bookRepository;
    private final MemberRepository memberRepository;

    public DataLoader(BookRepository bookRepository, MemberRepository memberRepository) {
        this.bookRepository = bookRepository;
        this.memberRepository = memberRepository;
    }

    @Override
    public void run(String... args) {
        if (bookRepository.count() == 0) {
            bookRepository.saveAll(List.of(
                    new Book("Head First Java", "Kathy Sierra", "9780596009205", 3),
                    new Book("Effective Java", "Joshua Bloch", "9780134685991", 2),
                    new Book("Clean Code", "Robert C. Martin", "9780132350884", 2),
                    new Book("Spring Boot in Action", "Craig Walls", "9781617292545", 1),
                    new Book("Let Us C", "Yashavant Kanetkar", "9788183331630", 4)
            ));
        }
        if (memberRepository.count() == 0) {
            memberRepository.saveAll(List.of(
                    new Member("Aarav Sharma", "aarav@example.com", "9876543210"),
                    new Member("Priya Nair", "priya@example.com", "9123456780"),
                    new Member("Rohan Patil", "rohan@example.com", "")
            ));
        }
    }
}
