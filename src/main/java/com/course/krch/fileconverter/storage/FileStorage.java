package com.course.krch.fileconverter.storage;

import com.course.krch.fileconverter.exception.StorageException;
import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

@Component
@RequiredArgsConstructor
public class FileStorage {

    private final MinioClient minioClient;

    public void downloadToFile(String bucket, String key, Path destination) {
        try (InputStream input = minioClient.getObject(
                GetObjectArgs.builder()
                        .bucket(bucket)
                        .object(key)
                        .build()
        )) {
            Files.copy(input, destination, StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            throw new StorageException("Не удалось скачать файл из хранилища: " + key, e);
        }
    }

    public void uploadFromFile(String bucket, String key, Path file, String contentType) {
        try (InputStream stream = Files.newInputStream(file)) {
            long size = Files.size(file);
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(key)
                    .stream(stream, size, -1)
                    .contentType(contentType)
                    .build());
        } catch (Exception e) {
            throw new StorageException("Не удалось загрузить файл в хранилище: " + key, e);
        }
    }
}
