CREATE TABLE books (
                       id BIGSERIAL PRIMARY KEY,
                       title VARCHAR(200) NOT NULL,
                       author VARCHAR(100) NOT NULL,
                       isbn VARCHAR(20) UNIQUE,
                       published_year INTEGER,
                       created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                       updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Create indexes for better query performance
CREATE INDEX idx_books_title ON books(title);
CREATE INDEX idx_books_author ON books(author);
CREATE INDEX idx_books_isbn ON books(isbn);

-- Insert sample data for testing
INSERT INTO books (title, author, isbn, published_year) VALUES
                                                            ('Clean Code', 'Robert C. Martin', '978-0132350884', 2008),
                                                            ('The Pragmatic Programmer', 'David Thomas, Andrew Hunt', '978-0135957059', 2019),
                                                            ('Design Patterns', 'Erich Gamma', '978-0201633610', 1994),
                                                            ('Effective Java', 'Joshua Bloch', '978-0134685991', 2017);