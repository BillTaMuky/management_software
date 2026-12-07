package com.example.management_software.domain.file;

import com.example.management_software.domain.model.MemberRole;

import java.util.EnumSet;
import java.util.Set;

public enum FileKind {
    ATTACHMENT("attachments", EnumSet.of(MemberRole.MANAGER, MemberRole.DEVELOPER, MemberRole.TESTER)),
    BUILD("builds", EnumSet.of(MemberRole.MANAGER));

    private final String folder;
    private final Set<MemberRole> allowedRoles;

    FileKind(String folder, Set<MemberRole> allowedRoles) {
        this.folder = folder;
        this.allowedRoles = allowedRoles;
    }

    public String folder() {
        return folder;
    }

    public Set<MemberRole> allowedRoles() {
        return allowedRoles;
    }
}
