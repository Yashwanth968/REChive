package dev.proof.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class EvidenceStorageService {
    private static final Set<String> ALLOWED_EXTENSIONS =
            Set.of("pdf", "png", "jpg", "jpeg", "webp", "txt", "doc", "docx", "ppt", "pptx");

    private final Path uploadRoot;

    public EvidenceStorageService(@Value("${proof.upload-dir}") String uploadDir) {
        this.uploadRoot = Path.of(uploadDir).toAbsolutePath().normalize();
    }

    public StoredEvidence store(MultipartFile file) throws IOException {
        String originalName = StringUtils.cleanPath(file.getOriginalFilename() == null
                ? "evidence" : file.getOriginalFilename());
        if (file.isEmpty()) {
            throw new IllegalArgumentException("The selected evidence file is empty.");
        }
        if (originalName.contains("..") || originalName.contains("/") || originalName.contains("\\")) {
            throw new IllegalArgumentException("The evidence filename is not valid.");
        }

        int extensionSeparator = originalName.lastIndexOf('.');
        String extension = extensionSeparator < 0
                ? "" : originalName.substring(extensionSeparator + 1).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("Use a PDF, image, text, Word, or PowerPoint evidence file.");
        }

        Files.createDirectories(uploadRoot);
        String storageKey = UUID.randomUUID().toString() + "." + extension;
        Path destination = uploadRoot.resolve(storageKey).normalize();
        if (!destination.getParent().equals(uploadRoot)) {
            throw new IllegalArgumentException("The evidence destination is not valid.");
        }
        file.transferTo(destination);
        return new StoredEvidence(originalName, storageKey, file.getContentType(), file.getSize());
    }

    public Path resolve(String storageKey) {
        Path path = uploadRoot.resolve(storageKey).normalize();
        if (!path.getParent().equals(uploadRoot)) {
            throw new IllegalArgumentException("The evidence file is not available.");
        }
        return path;
    }

    public record StoredEvidence(String originalName, String storageKey, String contentType, long fileSize) {
    }
}
