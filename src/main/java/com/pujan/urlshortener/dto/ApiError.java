package com.pujan.urlshortener.dto;

import java.util.List;

public record ApiError(
        String code,
        String message,
        List<String> details
) {
}
