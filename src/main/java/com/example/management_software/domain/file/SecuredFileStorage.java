package com.example.management_software.domain.file;

import com.example.management_software.domain.CurrentUser;
import com.example.management_software.service.ProjectAccessChecker;

import java.io.InputStream;

/** Proxy: єдиний FileStorage, доступний іншим класам; перевіряє права й ліміти. */
public class SecuredFileStorage implements FileStorage {

    private final FileStorage target;
    private final ProjectAccessChecker access;
    private final CurrentUser currentUser;
    private final FileLimits limits;

    public SecuredFileStorage(FileStorage target, ProjectAccessChecker access,
                              CurrentUser currentUser, FileLimits limits) {
        this.target = target;
        this.access = access;
        this.currentUser = currentUser;
        this.limits = limits;
    }

    @Override
    public StoredFile save(FileUpload u) {
        access.requireRole(u.projectId(), currentUser.get(), u.kind().allowedRoles());
        limits.check(u);
        return target.save(u);
    }

    @Override
    public InputStream open(StoredFile f) {
        access.requireMember(f.projectId(), currentUser.get());
        return target.open(f);
    }

    @Override
    public void delete(StoredFile f) {
        access.requireEditor(f.projectId(), currentUser.get());
        target.delete(f);
    }
}
