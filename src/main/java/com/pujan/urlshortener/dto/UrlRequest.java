package com.pujan.urlshortener.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class UrlRequest {

    @NotBlank(message = "longUrl must not be blank")
    @Pattern(
        regexp = "^(https?://)[\\w.-]+(:\\d+)?(/.*)?$",
        message = "longUrl must be a valid http(s) URL"
    )
    private String longUrl;

    public String getLongUrl() {
        return longUrl;
    }

    public void setLongUrl(String longUrl) {
        this.longUrl = longUrl;
    }
}
