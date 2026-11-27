package com.ebookstore.catalog.author;

import com.ebookstore.catalog.author.dto.AuthorRequest;
import com.ebookstore.catalog.author.dto.AuthorResponse;
import com.ebookstore.catalog.book.BookRepository;
import com.ebookstore.catalog.book.dto.BookSummaryResponse;
import com.ebookstore.common.dto.PagedResponse;
import com.ebookstore.common.exception.ResourceNotFoundException;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Business logic for author management.
 */
@Service
@Transactional
public class AuthorService {

    private final AuthorRepository authorRepository;
    private final BookRepository   bookRepository;

    public AuthorService(AuthorRepository authorRepository, BookRepository bookRepository) {
        this.authorRepository = authorRepository;
        this.bookRepository   = bookRepository;
    }

    // ── Public read operations ────────────────────────────────────────────────

    /** Returns all authors ordered by name. */
    @Transactional(readOnly = true)
    public List<AuthorResponse> listAllAuthors() {
        return authorRepository.findAll().stream()
                .map(AuthorResponse::new)
                .toList();
    }

    /**
     * Returns an author with their active books (paginated).
     *
     * @throws ResourceNotFoundException if no author with the given ID exists
     */
    @Transactional(readOnly = true)
    public AuthorResponse getAuthor(UUID id) {
        Author author = authorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Author", "id", id));
        return new AuthorResponse(author);
    }

    /**
     * Returns active books by the given author (paginated).
     */
    @Transactional(readOnly = true)
    public PagedResponse<BookSummaryResponse> getAuthorBooks(UUID authorId, Pageable pageable) {
        if (!authorRepository.existsById(authorId)) {
            throw new ResourceNotFoundException("Author", "id", authorId);
        }
        return new PagedResponse<>(
                bookRepository.findByAuthorIdAndActiveTrue(authorId, pageable)
                        .map(BookSummaryResponse::new));
    }

    // ── Admin write operations ────────────────────────────────────────────────

    /** Creates a new author. */
    public AuthorResponse createAuthor(AuthorRequest request) {
        Author author = new Author();
        applyRequest(author, request);
        return new AuthorResponse(authorRepository.save(author));
    }

    /**
     * Updates an existing author.
     *
     * @throws ResourceNotFoundException if no author with the given ID exists
     */
    public AuthorResponse updateAuthor(UUID id, AuthorRequest request) {
        Author author = authorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Author", "id", id));
        applyRequest(author, request);
        return new AuthorResponse(authorRepository.save(author));
    }

    // ── Internal helpers ──────────────────────────────────────────────────────

    private void applyRequest(Author author, AuthorRequest request) {
        author.setName(request.getName());
        author.setBio(request.getBio());
        author.setNationality(request.getNationality());
    }
}
