package com.course.krch.fileconverter.conversion;

import com.course.krch.fileconverter.exception.conversion.EmptyArchiveException;
import com.course.krch.fileconverter.exception.conversion.InvalidArchiveException;
import com.course.krch.fileconverter.exception.conversion.TooManyFilesInArchiveException;
import com.course.krch.fileconverter.exception.conversion.UnsupportedFileTypeException;
import com.course.krch.fileconverter.storage.FileStorage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.FileSystemUtils;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

@Slf4j
@Service
@RequiredArgsConstructor
public class ConversionService {

    private static final String PDF_CONTENT_TYPE = "application/pdf";
    private static final String ZIP_CONTENT_TYPE = "application/zip";

    private static final int MAX_FILES_IN_ARCHIVE = 100;

    private final FileStorage fileStorage;
    private final List<Converter> converters;

    public String convert(UUID fileId, String bucket, String key) {
        try {
            String fileName = getFileName(key);
            String fileType = getFileExtension(fileName);

            if ("zip".equalsIgnoreCase(fileType)) {
                return convertZipFile(fileId, bucket, key);
            }

            return convertFile(fileId, bucket, key);
        } catch (IOException e) {
            throw new UncheckedIOException("Ошибка при обработке файла: " + key, e);
        }
    }

    private String convertFile(UUID fileId, String bucket, String key) throws IOException {
        String fileName = getFileName(key);
        String fileType = getFileExtension(fileName);
        Converter converter = getConverter(fileType);

        Path tempDir = Files.createTempDirectory("convert-" + fileId + "-");
        try {
            Path tempInput = tempDir.resolve("input." + fileType);
            Path tempOutput = tempDir.resolve("output.pdf");
            fileStorage.downloadToFile(bucket, key, tempInput);

            converter.convert(tempInput, tempOutput);

            String outputFileName = replaceFileExtension(fileName, "pdf");
            String outputKey = buildOutputKey(fileId, outputFileName);
            fileStorage.uploadFromFile(bucket, outputKey, tempOutput, PDF_CONTENT_TYPE);

            return outputKey;
        } finally {
            deleteTempDirectory(tempDir);
        }
    }

    private String convertZipFile(UUID fileId, String bucket, String key) throws IOException {
        String fileName = getFileName(key);

        Path tempDir = Files.createTempDirectory("convert-" + fileId + "-");
        try {
            Path tempInput = tempDir.resolve("input.zip");
            Path tempOutput = tempDir.resolve("output.zip");
            fileStorage.downloadToFile(bucket, key, tempInput);

            try (ZipFile zipFile = new ZipFile(tempInput.toFile())) {

                validateZipEntries(zipFile);

                try (ZipOutputStream zipOutputStream = new ZipOutputStream(Files.newOutputStream(tempOutput))) {
                    convertZipEntries(zipFile, tempDir, zipOutputStream);
                }
            } catch (ZipException e) {
                throw new InvalidArchiveException("Некорректный ZIP-архив: " + key, e);
            }

            String outputKey = buildOutputKey(fileId, fileName);
            fileStorage.uploadFromFile(bucket, outputKey, tempOutput, ZIP_CONTENT_TYPE);

            return outputKey;
        } finally {
            deleteTempDirectory(tempDir);
        }
    }

    private void validateZipEntries(ZipFile zipFile) {
        int count = 0;
        Enumeration<? extends ZipEntry> entries = zipFile.entries();
        while (entries.hasMoreElements()) {
            ZipEntry entry = entries.nextElement();
            if (!entry.isDirectory()) {
                if (++count > MAX_FILES_IN_ARCHIVE) {
                    throw new TooManyFilesInArchiveException("Превышен лимит файлов в архиве: " + MAX_FILES_IN_ARCHIVE);
                }
                getConverter(getFileExtension(getFileName(entry.getName())));
            }
        }
        if (count == 0) {
            throw new EmptyArchiveException("Архив не содержит файлов для обработки");
        }
    }

    private void convertZipEntries(ZipFile zipFile, Path outputDir, ZipOutputStream zipOutputStream) throws IOException {
        Enumeration<? extends ZipEntry> entries = zipFile.entries();
        while (entries.hasMoreElements()) {
            ZipEntry entry = entries.nextElement();

            if (entry.isDirectory()) {
                continue;
            }

            String entryName = entry.getName();
            String fileName = getFileName(entryName);
            String fileType = getFileExtension(fileName);

            Converter converter = getConverter(fileType);

            Path tempInput = outputDir.resolve("input." + fileType);
            Path tempOutput = outputDir.resolve("output.pdf");

            try (InputStream input = zipFile.getInputStream(entry)) {
                Files.copy(input, tempInput);
            }

            converter.convert(tempInput, tempOutput);

            String outputFileName = replaceFileExtension(entryName, "pdf");

            zipOutputStream.putNextEntry(new ZipEntry(outputFileName));
            Files.copy(tempOutput, zipOutputStream);
            zipOutputStream.closeEntry();

            Files.delete(tempInput);
            Files.delete(tempOutput);
        }
    }

    private Converter getConverter(String fileType) {
        return converters.stream()
                .filter(c -> c.supports(fileType))
                .findFirst()
                .orElseThrow(() -> new UnsupportedFileTypeException("Формат не поддерживается: " + fileType));
    }

    private String getFileName(String path) {
        return path.substring(path.lastIndexOf('/') + 1);
    }

    private String getFileExtension(String fileName) {
        int dotIndex = fileName.lastIndexOf(".");

        if (dotIndex > 0 && dotIndex < fileName.length() - 1) {
            return fileName.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
        }

        return "";
    }

    private String replaceFileExtension(String path, String extension) {
        int fileNameStart = path.lastIndexOf('/') + 1;
        int dotIndex = path.lastIndexOf('.');

        if (dotIndex <= fileNameStart) {
            return path + "." + extension;
        }

        return path.substring(0, dotIndex) + "." + extension;
    }

    private String buildOutputKey(UUID fileId, String fileName) {
        return String.format("converted/%s/%s", fileId, fileName);
    }

    private void deleteTempDirectory(Path tempDir) {
        try {
            FileSystemUtils.deleteRecursively(tempDir);
        } catch (IOException e) {
            log.warn("Ошибка при удалении временной директории: {}", tempDir, e);
        }
    }
}
