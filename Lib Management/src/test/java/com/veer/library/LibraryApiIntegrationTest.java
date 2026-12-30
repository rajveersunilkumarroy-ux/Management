package com.veer.library;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration test: starts the whole Spring app with the H2 database and sends
 * real HTTP-style requests through MockMvc (controller -> service -> repository -> H2).
 * DataLoader has already added 5 books and 3 members.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD) // fresh database for each test
class LibraryApiIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Test
    void listsSampleBooks() throws Exception {
        mockMvc.perform(get("/api/books"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5));
    }

    @Test
    void searchFindsBookByTitle() throws Exception {
        mockMvc.perform(get("/api/books").param("search", "clean"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Clean Code"));
    }

    @Test
    void addBookReturns201() throws Exception {
        String json = """
                {"title": "Java Concurrency in Practice", "author": "Brian Goetz", "isbn": "9780321349606", "totalCopies": 2}
                """;
        mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.availableCopies").value(2));
    }

    @Test
    void invalidBookReturns400WithMessages() throws Exception {
        String json = """
                {"title": "", "author": "Someone", "isbn": "123", "totalCopies": 0}
                """;
        mockMvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messages", hasItem("title is required")))
                .andExpect(jsonPath("$.messages", hasItem("totalCopies must be at least 1")));
    }

    @Test
    void unknownBookReturns404() throws Exception {
        mockMvc.perform(get("/api/books/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.messages[0]").value("Book not found with id 999"));
    }

    @Test
    void borrowAndReturnFlow() throws Exception {
        // Book 4 "Spring Boot in Action" has only 1 copy
        mockMvc.perform(post("/api/loans/borrow").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memberId\": 1, \"bookId\": 4}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("BORROWED"))
                .andExpect(jsonPath("$.book.availableCopies").value(0));

        // Second member can't get it: no copies left -> 409
        mockMvc.perform(post("/api/loans/borrow").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memberId\": 2, \"bookId\": 4}"))
                .andExpect(status().isConflict());

        // Return it (loan id 1) -> copy is back, no fine because it's on time
        mockMvc.perform(put("/api/loans/1/return"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RETURNED"))
                .andExpect(jsonPath("$.fine").value(0))
                .andExpect(jsonPath("$.book.availableCopies").value(1));
    }

    @Test
    void duplicateMemberEmailReturns409() throws Exception {
        String json = """
                {"name": "Another Aarav", "email": "aarav@example.com", "phone": "9999999999"}
                """;
        mockMvc.perform(post("/api/members").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isConflict());
    }
}
