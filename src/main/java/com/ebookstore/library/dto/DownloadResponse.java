package com.ebookstore.library.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Response returned when a customer successfully initiates a download.
 */
@Schema(description = "Ebook download response")
public class DownloadResponse {

    private final String downloadUrl;
    private final int    remainingDownloads;

    public DownloadResponse(String downloadUrl, int remainingDownloads) {
        this.downloadUrl        = downloadUrl;
        this.remainingDownloads = remainingDownloads;
    }

    public String getDownloadUrl()       { return downloadUrl; }
    public int    getRemainingDownloads(){ return remainingDownloads; }
}
