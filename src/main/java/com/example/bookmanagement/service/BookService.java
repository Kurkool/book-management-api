package com.example.bookmanagement.service;

import com.example.bookmanagement.api.dto.BookResponse;
import com.example.bookmanagement.api.dto.CreateBookRequest;
import com.example.bookmanagement.domain.Book;
import com.example.bookmanagement.domain.BookRepository;
import com.example.bookmanagement.support.BuddhistEra;
import java.time.LocalDate;
import java.time.Year;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookService {

    private final BookRepository repository;

    public BookService(BookRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public BookResponse create(CreateBookRequest request) {
        LocalDate gregorianDate = parseAndValidate(request.publishedDate());

        Book book = Book.builder()
                .title(request.title())
                .author(request.author())
                .publishedDate(gregorianDate)
                .build();

        Book saved = repository.save(book);
        return BookResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public Page<BookResponse> findByAuthor(String author, Pageable pageable) {
        return repository.findByAuthor(author, pageable).map(BookResponse::from);
    }

    private LocalDate parseAndValidate(String buddhistDateInput) {
        LocalDate gregorianDate;
        try {
            gregorianDate = BuddhistEra.parse(buddhistDateInput);
        } catch (IllegalArgumentException e) {
            throw new InvalidPublishedDateException("publishedDate " + e.getMessage());
        }
        validateYearRange(gregorianDate);
        return gregorianDate;
    }

    private void validateYearRange(LocalDate gregorianDate) {
        int year = gregorianDate.getYear();
        int currentYear = Year.now().getValue();
        if (year <= 1000) {
            throw new InvalidPublishedDateException(
                    "publishedDate year must be > 1000 (Gregorian), got: " + year);
        }
        if (year > currentYear) {
            throw new InvalidPublishedDateException(
                    "publishedDate year must be <= " + currentYear + " (current year), got: " + year);
        }
    }
}
