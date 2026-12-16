package com.uet.auction.common.util;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Base64;
import java.util.UUID;

/**
 * Tiện ích xử lý lưu trữ, mã hóa Base64 và phân giải đường dẫn ảnh sản phẩm
 * dùng chung cho Client và Server.
 */
public final class ImageStorageUtil {
    public static final Path IMAGE_DIR = Path.of("data", "images");
    private static final int MAX_IMAGE_DIMENSION = 1024;
    private static final long COMPRESS_THRESHOLD_BYTES = 400L * 1024;
    private static final long MAX_RAW_BYTES = 5L * 1024 * 1024;

    private ImageStorageUtil() {
    }

    public static String normalizePath(String path) {
        if (path == null || path.isBlank()) {
            return null;
        }
        return path.trim().replace('\\', '/');
    }

    public static String extractSafeFileName(String path) {
        if (path == null || path.isBlank()) {
            return null;
        }
        String normalized = path.trim().replace('\\', '/');
        int idx = normalized.lastIndexOf('/');
        String name = idx >= 0 ? normalized.substring(idx + 1) : normalized;
        name = name.replace("..", "_").replaceAll("[\\\\/:*?\"<>|]", "_");
        return name.isBlank() ? null : name;
    }

    public static Path resolveLocalFile(String imagePath) {
        if (imagePath == null || imagePath.isBlank()) {
            return null;
        }
        Path direct = Path.of(imagePath);
        if (Files.isRegularFile(direct)) {
            return direct;
        }
        String safeName = extractSafeFileName(imagePath);
        if (safeName != null) {
            Path inDir = IMAGE_DIR.resolve(safeName);
            if (Files.isRegularFile(inDir)) {
                return inDir;
            }
        }
        return null;
    }

    public static String resolveImageUri(String imagePath) {
        if (imagePath == null || imagePath.isBlank()) {
            return null;
        }
        String trimmed = imagePath.trim();
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://") || trimmed.startsWith("data:")) {
            return trimmed;
        }
        Path local = resolveLocalFile(trimmed);
        return local != null ? local.toUri().toString() : null;
    }

    public static String copyToLocalImageDir(Path source) throws IOException {
        Files.createDirectories(IMAGE_DIR);
        String safeName = extractSafeFileName(source.getFileName().toString());
        String savedName = UUID.randomUUID().toString().substring(0, 8) + "_" + (safeName != null ? safeName : "image.png");
        Path dest = IMAGE_DIR.resolve(savedName);
        Files.copy(source, dest, StandardCopyOption.REPLACE_EXISTING);
        return normalizePath(dest.toString());
    }

    public static String encodeFileToBase64(String imagePath) {
        Path local = resolveLocalFile(imagePath);
        if (local == null) {
            return null;
        }
        try {
            byte[] bytes = Files.readAllBytes(local);
            if (bytes.length > COMPRESS_THRESHOLD_BYTES) {
                byte[] compressed = compressToJpegIfPossible(bytes);
                if (compressed != null && compressed.length < bytes.length) {
                    bytes = compressed;
                }
            }
            if (bytes.length > MAX_RAW_BYTES) {
                return null;
            }
            return Base64.getEncoder().encodeToString(bytes);
        } catch (IOException e) {
            return null;
        }
    }

    public static String saveBase64Image(String base64, String preferredFileName) {
        if (base64 == null || base64.isBlank()) {
            return null;
        }
        try {
            String clean = base64.trim();
            int commaIdx = clean.indexOf(',');
            if (clean.startsWith("data:") && commaIdx >= 0) {
                clean = clean.substring(commaIdx + 1);
            }
            byte[] bytes = Base64.getDecoder().decode(clean);
            if (bytes.length == 0 || bytes.length > MAX_RAW_BYTES) {
                return null;
            }
            Files.createDirectories(IMAGE_DIR);
            String safeName = extractSafeFileName(preferredFileName);
            if (safeName == null) {
                safeName = UUID.randomUUID().toString().substring(0, 8) + ".png";
            }
            Path dest = IMAGE_DIR.resolve(safeName);
            Files.write(dest, bytes);
            return normalizePath(dest.toString());
        } catch (Exception e) {
            return null;
        }
    }

    public static String ensureUniqueServerFileName(String preferredFileName) {
        String safeName = extractSafeFileName(preferredFileName);
        if (safeName == null) {
            return UUID.randomUUID().toString().substring(0, 8) + ".png";
        }
        if (safeName.matches("^[0-9a-fA-F]{8}_.+")) {
            return safeName;
        }
        return UUID.randomUUID().toString().substring(0, 8) + "_" + safeName;
    }

    private static byte[] compressToJpegIfPossible(byte[] rawBytes) {
        try {
            BufferedImage src = ImageIO.read(new ByteArrayInputStream(rawBytes));
            if (src == null) {
                return null;
            }
            int w = src.getWidth();
            int h = src.getHeight();
            double scale = Math.min(1.0, (double) MAX_IMAGE_DIMENSION / Math.max(w, h));
            int newW = Math.max(1, (int) Math.round(w * scale));
            int newH = Math.max(1, (int) Math.round(h * scale));

            BufferedImage rgb = new BufferedImage(newW, newH, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = rgb.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.fillRect(0, 0, newW, newH);
            g.drawImage(src, 0, 0, newW, newH, null);
            g.dispose();

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            if (!ImageIO.write(rgb, "jpg", baos)) {
                return null;
            }
            return baos.toByteArray();
        } catch (Exception e) {
            return null;
        }
    }
}
