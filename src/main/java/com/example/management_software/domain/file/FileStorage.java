package com.example.management_software.domain.file;

import java.io.InputStream;

public interface FileStorage {

    StoredFile save(FileUpload upload);

    InputStream open(StoredFile file);

    void delete(StoredFile file);
}
