package com.ducanh.unievent.service;

import com.ducanh.unievent.common.model.ImageUploadResult;
import com.ducanh.unievent.common.service.CloudinaryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ducanh.unievent.dto.request.ChangePasswordRequest;
import com.ducanh.unievent.dto.request.UpdateUserRequest;
import com.ducanh.unievent.dto.response.UserResponse;
import com.ducanh.unievent.entity.User;
import com.ducanh.unievent.exception.ApiException;
import com.ducanh.unievent.exception.ErrorCode;
import com.ducanh.unievent.mapper.UserMapper;
import com.ducanh.unievent.repository.UserRepository;
import com.ducanh.unievent.security.SecurityHelper;

import lombok.RequiredArgsConstructor;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {
    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final SecurityHelper securityHelper;
    private final PasswordEncoder passwordEncoder;
    private final CloudinaryService cloudinaryService;

    public UserResponse getMyProfile() {
        User user = securityHelper.getCurrentUser();
        return userMapper.toUserResponse(user);
    }

    @Transactional
    public UserResponse updateMyProfile(UpdateUserRequest request) {
        User user = securityHelper.getCurrentUser();
        userMapper.updateUser(user, request);

        return userMapper.toUserResponse(userRepository.save(user));
    }

    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        User user = securityHelper.getCurrentUser();
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword()))
            throw new ApiException(ErrorCode.INVALID_CURRENT_PASSWORD);
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }

    public UserResponse uploadAvatar(MultipartFile file) {
        User user = securityHelper.getCurrentUser();

        String previousAvatarKey = user.getAvatarKey();

        ImageUploadResult image = cloudinaryService.uploadAvatar(file);

        user.setAvatarUrl(image.getUrl());
        user.setAvatarKey(image.getPublicId());

        User savedUser;

        try {
            savedUser = userRepository.save(user);
        } catch (RuntimeException exception) {
            log.error(
                    "Failed to save avatar, userId={}, uploadedPublicId={}",
                    user.getId(),
                    image.getPublicId(),
                    exception);

            throw exception;
        }

        UserResponse response = userMapper.toUserResponse(savedUser);

        if (previousAvatarKey != null && !previousAvatarKey.isBlank()) {
            try {
                cloudinaryService.deleteImage(previousAvatarKey);
            } catch (RuntimeException exception) {
                log.error(
                        "Failed to delete previous avatar, userId={}, publicId={}",
                        user.getId(),
                        previousAvatarKey,
                        exception);
            }
        }



        return response;
    }
    public UserResponse deleteAvatar() {
        User user = securityHelper.getCurrentUser();

        String previousAvatarKey = user.getAvatarKey();

        user.setAvatarUrl(null);
        user.setAvatarKey(null);

        User savedUser = userRepository.save(user);
        UserResponse response = userMapper.toUserResponse(savedUser);

        if (previousAvatarKey != null && !previousAvatarKey.isBlank()) {
            try {
                cloudinaryService.deleteImage(previousAvatarKey);
            } catch (RuntimeException exception) {
                log.error(
                        "Failed to delete avatar, userId={}, publicId={}",
                        user.getId(),
                        previousAvatarKey,
                        exception);
            }
        }

        return response;
    }
}
