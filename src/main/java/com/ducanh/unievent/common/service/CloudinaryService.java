package com.ducanh.unievent.common.service;

import com.cloudinary.Cloudinary;
import com.ducanh.unievent.common.model.ImageUploadResult;
import com.ducanh.unievent.exception.ApiException;
import com.ducanh.unievent.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CloudinaryService {

    private static final long MAX_IMAGE_SIZE = 5 * 1024 * 1024;

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp");

    private final Cloudinary cloudinary;

    public ImageUploadResult uploadEventCover(MultipartFile file) {
        return uploadImage(file, "unievent/event-covers");
    }

    public ImageUploadResult uploadAvatar(MultipartFile file) {
        return uploadImage(file, "unievent/avatars");
    }

    private ImageUploadResult uploadImage(
            MultipartFile file, String prefix) {

        validateFile(file);

        String publicId = prefix + "/" + UUID.randomUUID();

        try {
            Map<?, ?> result = cloudinary.uploader().upload(
                    file.getBytes(),
                    Map.of(
                            "resource_type", "image",
                            "public_id", publicId,
                            "overwrite", false,
                            "allowed_formats",
                            List.of("jpg", "png", "webp")));

            String url = (String) result.get("secure_url");
            String uploadedPublicId =
                    (String) result.get("public_id");

            if (url == null || uploadedPublicId == null) {
                throw new ApiException(ErrorCode.IMAGE_UPLOAD_FAILED);
            }

            return new ImageUploadResult(url, uploadedPublicId);
        } catch (IOException exception) {
            throw new ApiException(ErrorCode.IMAGE_UPLOAD_FAILED);
        }
    }
    public void deleteImage(String publicId) {
        if (publicId == null || publicId.isBlank()) {
            return;
        }

        try {
            Map<?, ?> result = cloudinary.uploader().destroy(
                    publicId,
                    Map.of(
                            "resource_type", "image",
                            "invalidate", true));

            Object status = result.get("result");

            if (!"ok".equals(status) && !"not found".equals(status)) {
                throw new ApiException(ErrorCode.IMAGE_DELETE_FAILED);
            }
        } catch (IOException exception) {
            throw new ApiException(ErrorCode.IMAGE_DELETE_FAILED);
        }
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty() || file.getSize() > MAX_IMAGE_SIZE) {
            throw new ApiException(ErrorCode.INVALID_IMAGE);
        }

        String contentType = file.getContentType();

        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new ApiException(ErrorCode.INVALID_IMAGE);
        }
    }
}
