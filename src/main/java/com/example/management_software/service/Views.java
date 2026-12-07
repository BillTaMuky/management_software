package com.example.management_software.service;

import com.example.management_software.domain.model.MemberRole;
import com.example.management_software.domain.model.ProjectMember;
import com.example.management_software.domain.model.User;

import java.time.LocalDateTime;

/** Невеликі незмінні подання для шаблонів. */
public final class Views {

    private Views() {
    }

    public record UserView(Long id, String fullName, String email) {
        public static UserView of(User u) {
            return u == null ? null : new UserView(u.getId(), u.getFullName(), u.getEmail());
        }
    }

    public record MemberView(Long userId, String fullName, String email, MemberRole role, LocalDateTime joinedAt) {
        public static MemberView of(ProjectMember m) {
            User u = m.getUser();
            return new MemberView(u.getId(), u.getFullName(), u.getEmail(), m.getRole(), m.getJoinedAt());
        }
    }

    public record Option(Long id, String label) {
    }

    public record FileDownload(String fileName, String contentType, long size, java.io.InputStream content) {
    }
}
