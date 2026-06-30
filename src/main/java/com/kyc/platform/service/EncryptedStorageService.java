package com.kyc.platform.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.UUID;

@Service
public class EncryptedStorageService {

    @Value("${kyc.storage.dir}")
    private String storageDir;

    @Value("${kyc.storage.secret-key}")
    private String secretKey;

    private static final String ALGORITHM = "AES";

    private SecretKeySpec getSecretKeySpec() throws Exception {
        byte[] keyBytes = secretKey.getBytes("UTF-8");
        MessageDigest sha = MessageDigest.getInstance("SHA-256");
        keyBytes = sha.digest(keyBytes);
        keyBytes = Arrays.copyOf(keyBytes, 16); // Use 128-bit key
        return new SecretKeySpec(keyBytes, ALGORITHM);
    }

    public String storeFile(MultipartFile file, String documentType, String customerId) throws Exception {
        byte[] rawBytes = file.getBytes();
        byte[] encryptedBytes = encrypt(rawBytes);

        // Ensure directory exists
        Path dirPath = Paths.get(storageDir, customerId);
        Files.createDirectories(dirPath);

        // Generate unique filename
        String fileExtension = getFileExtension(file.getOriginalFilename());
        String fileName = documentType + "_" + UUID.randomUUID().toString() + fileExtension;
        Path filePath = dirPath.resolve(fileName);

        // Write encrypted bytes to disk
        try (FileOutputStream fos = new FileOutputStream(filePath.toFile())) {
            fos.write(encryptedBytes);
        }

        return filePath.toString();
    }

    public byte[] loadFile(String encryptedPath) throws Exception {
        Path filePath = Paths.get(encryptedPath);
        if (!Files.exists(filePath)) {
            throw new IOException("File not found at: " + encryptedPath);
        }
        byte[] encryptedBytes = Files.readAllBytes(filePath);
        return decrypt(encryptedBytes);
    }

    private byte[] encrypt(byte[] data) throws Exception {
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.ENCRYPT_MODE, getSecretKeySpec());
        return cipher.doFinal(data);
    }

    private byte[] decrypt(byte[] data) throws Exception {
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.DECRYPT_MODE, getSecretKeySpec());
        return cipher.doFinal(data);
    }

    public String calculateHash(MultipartFile file) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest(file.getBytes());
        StringBuilder hexString = new StringBuilder();
        for (byte b : hash) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) hexString.append('0');
            hexString.append(hex);
        }
        return hexString.toString();
    }

    private String getFileExtension(String fileName) {
        if (fileName == null) return ".bin";
        int lastIndex = fileName.lastIndexOf('.');
        return lastIndex == -1 ? ".bin" : fileName.substring(lastIndex);
    }
}
