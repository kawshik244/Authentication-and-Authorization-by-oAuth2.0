package com.writer.controller;

import com.writer.dto.BookRequest;
import com.writer.dto.BookResponse;
import com.writer.service.BookService;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Test API", description = "Test endpoints")
public class BookController {

    private final BookService bookService;

    // ============================================
    // PUBLIC ENDPOINTS (No Authentication Required)
    // ============================================

    @GetMapping("/public/books")
    @Operation(summary = "Test API", description = "Returns a test message")
    public ResponseEntity<List<BookResponse>> getAllBooksPublic() {
        log.info("Public: Fetching all books");
        List<BookResponse> books = bookService.getAllBooks();
        return ResponseEntity.ok(books);
    }

    @GetMapping("/public/books/{id}")
    public ResponseEntity<BookResponse> getBookByIdPublic(@PathVariable Long id) {
        log.info("Public: Fetching book with id: {}", id);
        BookResponse book = bookService.getBookById(id);
        return ResponseEntity.ok(book);
    }

    // ============================================
    // ADMIN-ONLY ENDPOINTS (Requires ROLE_ADMIN)
    // ============================================

    @PostMapping("/admin/books")
    public ResponseEntity<BookResponse> createBook(
            @Valid @RequestBody BookRequest request,
            Authentication authentication) {
        log.info("Admin: Creating book by {}", authentication.getName());
        BookResponse book = bookService.createBook(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(book);
    }

    @DeleteMapping("/admin/books/{id}")
    public ResponseEntity<String> deleteBook(
            @PathVariable Long id,
            Authentication authentication) {
        log.info("Admin: Deleting book {} by {}", id, authentication.getName());
        bookService.deleteBook(id);
        return ResponseEntity.ok("Book deleted successfully");
    }

    // ============================================
    // USER-ONLY ENDPOINTS (Requires ROLE_USER)
    // ============================================

    @GetMapping("/user/books")
    public ResponseEntity<List<BookResponse>> getAllBooksUser(Authentication authentication) {
        log.info("User: {} fetching all books", authentication.getName());
        List<BookResponse> books = bookService.getAllBooks();
        return ResponseEntity.ok(books);
    }

    @PutMapping("/user/books/{id}")
    public ResponseEntity<BookResponse> updateBook(
            @PathVariable Long id,
            @Valid @RequestBody BookRequest request,
            Authentication authentication) {
        log.info("User: {} updating book {}", authentication.getName(), id);
        BookResponse book = bookService.updateBook(id, request);
        return ResponseEntity.ok(book);
    }
}