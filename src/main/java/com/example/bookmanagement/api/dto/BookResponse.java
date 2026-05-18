package com.example.bookmanagement.api.dto;

import com.example.bookmanagement.domain.Book;
import com.example.bookmanagement.support.BuddhistEra;

public record BookResponse(
        Long id,
        String title,
        String author,
        String publishedDate
) {

    public static BookResponse from(Book book) {
        return new BookResponse(
                book.getId(),
                book.getTitle(),
                book.getAuthor(),
                BuddhistEra.format(book.getPublishedDate()));
    }
}
