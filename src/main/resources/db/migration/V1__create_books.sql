CREATE TABLE books (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    title           VARCHAR(500) NOT NULL,
    author          VARCHAR(255) NOT NULL,
    published_date  DATE         NOT NULL,
    PRIMARY KEY (id),
    KEY idx_books_author (author)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
