package com.ebookstore.common.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Generic paged response wrapper.
 *
 * <p>Wraps a Spring {@link Page} into a consistent JSON envelope so that
 * all paginated endpoints share the same response shape.
 *
 * <pre>
 * {
 *   "content":       [...],
 *   "page":          0,
 *   "size":          20,
 *   "totalElements": 100,
 *   "totalPages":    5,
 *   "last":          false
 * }
 * </pre>
 */
public class PagedResponse<T> {

    private final List<T> content;
    private final int page;
    private final int size;
    private final long totalElements;
    private final int totalPages;
    private final boolean last;

    public PagedResponse(Page<T> pageData) {
        this.content       = pageData.getContent();
        this.page          = pageData.getNumber();
        this.size          = pageData.getSize();
        this.totalElements = pageData.getTotalElements();
        this.totalPages    = pageData.getTotalPages();
        this.last          = pageData.isLast();
    }

    public List<T> getContent()       { return content; }
    public int getPage()              { return page; }
    public int getSize()              { return size; }
    public long getTotalElements()    { return totalElements; }
    public int getTotalPages()        { return totalPages; }
    public boolean isLast()           { return last; }
}
