package com.pujan.urlshortener.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.net.URI;
import java.net.URISyntaxException;

public class UrlRequest {

    @NotBlank(message = "longUrl must not be blank")
    @Size(max = 2048, message = "longUrl must not exceed 2048 characters")
    private String longUrl;

    public String getLongUrl() {
        return longUrl;
    }

    public void setLongUrl(String longUrl) {
        this.longUrl = longUrl;
    }

    @JsonIgnore
    @AssertTrue(message = "longUrl must be a valid HTTP or HTTPS URL")
    public boolean isValidHttpUrl() {
        if (longUrl == null || longUrl.isBlank()) {
            return true;
        }

        try {
            URI uri = new URI(longUrl);

            String scheme = uri.getScheme();

            if (!"http".equalsIgnoreCase(scheme)
                    && !"https".equalsIgnoreCase(scheme)) {
                return false;
            }

            if (uri.getHost() == null || uri.getHost().isBlank()) {
                return false;
            }

            if (uri.getUserInfo() != null) {
                return false;
            }

            if (uri.getRawAuthority().endsWith(":")) {
                return false;
            }

            int port = uri.getPort();

            return port == -1 || (port >= 1 && port <= 65535);

        } catch (URISyntaxException ex) {
            return false;
        }
    }
}
