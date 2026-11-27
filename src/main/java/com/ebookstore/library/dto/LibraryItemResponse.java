package com.ebookstore.library.dto;

import com.ebookstore.library.EbookAccess;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

/**
 * Single entry in the user's ebook library.
 */
@Schema(description = "Purchased ebook access entry")
public class LibraryItemResponse {

    private final UUID    accessId;
    private final UUID    bookId;
    private final String  bookTitle;
    private final String  authorName;
    private final UUID    orderId;
    private final int     downloadCount;
    private final int     maxDownloads;
    private final Instant accessExpiresAt;
    private final Instant grantedAt;
    private final boolean revoked;

    public LibraryItemResponse(EbookAccess access) {
        this.accessId       = access.getId();
        this.bookId         = access.getBook().getId();
        this.bookTitle      = access.getBook().getTitle();
        this.authorName     = access.getBook().getAuthor().getName();
        this.orderId        = access.getOrderId();
        this.downloadCount  = access.getDownloadCount();
        this.maxDownloads   = access.getMaxDownloads();
        this.accessExpiresAt = access.getAccessExpiresAt();
        this.grantedAt      = access.getGrantedAt();
        this.revoked        = access.isRevoked();
    }

    public UUID    getAccessId()        { return accessId; }
    public UUID    getBookId()          { return bookId; }
    public String  getBookTitle()       { return bookTitle; }
    public String  getAuthorName()      { return authorName; }
    public UUID    getOrderId()         { return orderId; }
    public int     getDownloadCount()   { return downloadCount; }
    public int     getMaxDownloads()    { return maxDownloads; }
    public Instant getAccessExpiresAt() { return accessExpiresAt; }
    public Instant getGrantedAt()       { return grantedAt; }
    public boolean isRevoked()          { return revoked; }
}
