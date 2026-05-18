package com.example.bookmanagement.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.bookmanagement.domain.Book;
import com.example.bookmanagement.domain.BookRepository;
import com.example.bookmanagement.support.AbstractIntegrationTest;
import java.time.LocalDate;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

class BookControllerIT extends AbstractIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private BookRepository repository;

    @BeforeEach
    void cleanDb() {
        repository.deleteAll();
    }

    @Test
    void postBook_happyPath_storesGregorianDate() throws Exception {
        String json = """
                {
                  "title": "สามก๊ก",
                  "author": "เจ้าพระยาพระคลัง (หน)",
                  "publishedDate": "2567-05-17"
                }
                """;

        mockMvc.perform(post("/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.title").value("สามก๊ก"))
                .andExpect(jsonPath("$.author").value("เจ้าพระยาพระคลัง (หน)"))
                .andExpect(jsonPath("$.publishedDate").value("2567-05-17"));

        var all = repository.findAll();
        assertThat(all).hasSize(1);
        assertThat(all.get(0).getPublishedDate()).isEqualTo(LocalDate.of(2024, 5, 17));
    }

    @Test
    void postBook_buddhistLeapDay_storesCorrectGregorianDate() throws Exception {
        // BE 2567 is NOT a leap year in proleptic Gregorian, but CE 2024 IS — so this
        // round-trip only works because the service splits the date components before
        // calling LocalDate.of, rather than parsing the BE string first.
        String json = """
                {
                  "title": "Leap Day Book",
                  "author": "Calendar Author",
                  "publishedDate": "2567-02-29"
                }
                """;

        mockMvc.perform(post("/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.publishedDate").value("2567-02-29"));

        var all = repository.findAll();
        assertThat(all).hasSize(1);
        assertThat(all.get(0).getPublishedDate()).isEqualTo(LocalDate.of(2024, 2, 29));
    }

    @Test
    void postBook_blankTitle_returns400() throws Exception {
        String json = """
                {
                  "title": "  ",
                  "author": "Somchai",
                  "publishedDate": "2567-05-17"
                }
                """;

        mockMvc.perform(post("/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors[*].field", hasItem("title")));
    }

    @Test
    void postBook_blankAuthor_returns400() throws Exception {
        String json = """
                {
                  "title": "Title",
                  "author": "",
                  "publishedDate": "2567-05-17"
                }
                """;

        mockMvc.perform(post("/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field", hasItem("author")));
    }

    @Test
    void postBook_yearTooEarly_returns400() throws Exception {
        // Buddhist 1500 -> Gregorian 957 (<= 1000)
        String json = """
                {
                  "title": "Old Book",
                  "author": "Someone",
                  "publishedDate": "1500-01-01"
                }
                """;

        mockMvc.perform(post("/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field", hasItem("publishedDate")));
    }

    @Test
    void postBook_yearInFuture_returns400() throws Exception {
        int currentBuddhistYear = java.time.Year.now().getValue() + 543;
        String json = """
                {
                  "title": "Future Book",
                  "author": "Someone",
                  "publishedDate": "%d-01-01"
                }
                """.formatted(currentBuddhistYear + 1);

        mockMvc.perform(post("/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field", hasItem("publishedDate")));
    }

    @Test
    void postBook_malformedDate_returns400() throws Exception {
        String json = """
                {
                  "title": "Title",
                  "author": "Author",
                  "publishedDate": "2567/05/17"
                }
                """;

        mockMvc.perform(post("/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field", hasItem("publishedDate")));
    }

    @Test
    void getBooks_noMatches_returnsEmptyPage() throws Exception {
        repository.save(Book.builder()
                .title("Other Book")
                .author("Other Author")
                .publishedDate(LocalDate.of(2024, 1, 1))
                .build());

        mockMvc.perform(get("/books").param("author", "Nobody"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").value(0));
    }

    @Test
    void getBooks_filtersByAuthor() throws Exception {
        repository.save(Book.builder()
                .title("Book A").author("Author One").publishedDate(LocalDate.of(2020, 1, 1))
                .build());
        repository.save(Book.builder()
                .title("Book B").author("Author One").publishedDate(LocalDate.of(2021, 1, 1))
                .build());
        repository.save(Book.builder()
                .title("Book C").author("Other").publishedDate(LocalDate.of(2022, 1, 1))
                .build());

        mockMvc.perform(get("/books").param("author", "Author One"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[*].author", everyItem(equalTo("Author One"))));
    }

    @Test
    void getBooks_missingAuthorParam_returns400() throws Exception {
        mockMvc.perform(get("/books"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getBooks_pagination_secondPageReturnsRemaining() throws Exception {
        IntStream.rangeClosed(1, 25).forEach(i -> repository.save(Book.builder()
                .title("Book " + i)
                .author("Paginated Author")
                .publishedDate(LocalDate.of(2020, 1, 1))
                .build()));

        mockMvc.perform(get("/books")
                        .param("author", "Paginated Author")
                        .param("page", "1")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(10));
    }
}
