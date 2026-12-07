package com.example.management_software.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.validation.BindingResult;
import org.springframework.validation.ObjectError;

import java.net.URI;

final class Flash {

    private Flash() {
    }

    static String firstError(BindingResult result) {
        return result.getAllErrors().stream().findFirst()
                .map(ObjectError::getDefaultMessage)
                .orElse("Перевірте введені дані");
    }

    /** Відносна адреса сторінки, з якої прийшов запит (без відкритого редиректу на чужий хост). */
    static String back(HttpServletRequest request, String fallback) {
        String referer = request.getHeader("Referer");
        if (referer == null) return fallback;
        try {
            URI uri = URI.create(referer);
            if (uri.getHost() != null && !uri.getHost().equalsIgnoreCase(request.getServerName())) return fallback;
            String path = uri.getRawPath();
            if (path == null || path.isBlank() || !path.startsWith("/")) return fallback;
            return uri.getRawQuery() == null ? path : path + "?" + uri.getRawQuery();
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
