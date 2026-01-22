package kr.adapterz.springboot.service;

import kr.adapterz.springboot.auth.JwtProvider;
import kr.adapterz.springboot.dto.*;
import kr.adapterz.springboot.entity.File;
import kr.adapterz.springboot.entity.RefreshToken;
import kr.adapterz.springboot.entity.User;
import kr.adapterz.springboot.exception.AuthorizedException;
import kr.adapterz.springboot.exception.NotFoundException;
import kr.adapterz.springboot.repository.*;
import kr.adapterz.springboot.util.FileUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.net.URI;
import java.net.URISyntaxException;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
@Validated
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final UserQueryRepository userQueryRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final FileRepository fileRepository;
    private final JwtProvider jwtProvider;
    private final PasswordEncoder passwordEncoder;

    // 회원가입
    @Transactional
    public SignupResponse createUser(SignupRequest signupRequest) {

        File profileImage = resolveProfileImage(signupRequest.getProfileImageUrl());

        User user = new User(
                signupRequest.getEmail(),
                passwordEncoder.encode(signupRequest.getPassword()),
                signupRequest.getNickname(),
                profileImage
        );

        User savedUser = userRepository.save(user);
        return SignupResponse.of(savedUser.getId());
    }

    // 로그인
    @Transactional
    public LoginResult login(LoginRequest loginRequest) {
        User user = userRepository.findByEmail(loginRequest.getEmail())
                .orElseThrow(() -> new AuthorizedException("INVALID_CREDENTIALS"));

        if (!passwordEncoder.matches(
                loginRequest.getPassword(),
                user.getPassword()
        )) {
            throw new AuthorizedException("INVALID_CREDENTIALS");
        }

        String accessToken = jwtProvider.createAccessToken(
                user.getId(),
                user.getEmail(),
                user.getNickname()
        );

        String refreshToken = jwtProvider.createRefreshToken(user.getId());
        refreshTokenRepository.deleteByUserId(user.getId());
        refreshTokenRepository.save(
                new RefreshToken(
                        refreshToken,
                        user.getId(),
                        LocalDateTime.now().plusDays(14)
                )
        );

        return new LoginResult(
                LoginResponse.of(user, accessToken, jwtProvider.getAccessTokenValidityInMilliseconds()),
                refreshToken
        );
    }

    // 액세스 토큰 재발급
    public TokenResult refreshAccessToken(String refreshToken) {
        RefreshToken saved = refreshTokenRepository.findByToken(refreshToken)
                .orElseThrow(() -> new AuthorizedException("UNAUTHORIZED"));

        if (saved.isExpired()) {
            refreshTokenRepository.delete(saved);
            throw new AuthorizedException("UNAUTHORIZED");
        }

        User user = userRepository.findById(saved.getUserId())
                .orElseThrow(() -> new AuthorizedException("UNAUTHORIZED"));

        String newAccessToken = jwtProvider.createAccessToken(
                user.getId(),
                user.getEmail(),
                user.getNickname()
        );

        // Refresh Token 회전 (Rotation)
        String newRefreshToken = jwtProvider.createRefreshToken(user.getId());
        refreshTokenRepository.delete(saved);
        refreshTokenRepository.save(
                new RefreshToken(
                        newRefreshToken,
                        user.getId(),
                        LocalDateTime.now().plusDays(14)
                )
        );

        return new TokenResult(
                new TokenInfo(newAccessToken, 3600),
                newRefreshToken
        );
    }

    @Transactional(readOnly = true)
    public UserInfoResponse getUser(Long userId) {
        User user = userQueryRepository.findByIdWithProfileImage(userId)
                .orElseThrow(() -> new NotFoundException("USER_NOT_FOUND"));
        return UserInfoResponse.from(user);
    }

    @Transactional
    public void updateNickname(Long userId, UpdateUserRequest updateUserRequest) {
        User user = userQueryRepository.findByIdWithProfileImage(userId)
                .orElseThrow(() -> new NotFoundException("USER_NOT_FOUND"));

        user.changeNickname(updateUserRequest.getNickname());
        applyProfileImage(user, updateUserRequest.getProfileImageUrl());
    }

    @Transactional
    public void deleteUser(Long userId) {
        userRepository.deleteById(userId);
    }

    // ========== Private Methods ==========
    private File resolveProfileImage(String profileImageUrl) {
        if (profileImageUrl == null || profileImageUrl.isBlank()) {
            return null;
        }

        // 1. 전체 URL에서 도메인을 떼고 상대 경로만 추출
        String relativePath = extractPathFromUrl(profileImageUrl);

        // 2. 추출된 상대 경로로 DB 조회
        return fileRepository.findByFilePath(relativePath)
                .orElseThrow(() -> new NotFoundException("PROFILE_IMAGE_NOT_FOUND"));
    }

    // URL에서 도메인을 제외한 경로(Path)만 추출하는 헬퍼 메서드
    private String extractPathFromUrl(String url) {
        try {
            // URI 파싱을 통해 path 부분만 가져옴
            URI uri = new URI(url);
            String path = uri.getPath();

            // 혹시 path가 null이면(잘못된 URL 등) 원본 반환
            return path != null ? path : url;

        } catch (URISyntaxException e) {
            // URL 형식이 아니라면(이미 상대경로이거나 잘못된 문자열) 그냥 원본 반환
            return url;
        }
    }

    // 프로필 이미지 적용
    private void applyProfileImage(User user, String requestedPath) {
        // 1. null 이면 제거
        if (requestedPath == null) {
            user.updateProfileImage(null);
            return;
        }

        // 프론트에서 온 전체 URL(http://...)을 DB용 상대 경로(/public/...)로 변환
        String relativePath = FileUtil.extractPathFromUrl(requestedPath);

        // 2. 현재 경로와 비교 (불필요한 갱신 방지)
        String currentPath = Optional.ofNullable(user.getProfileImage())
                .map(File::getFilePath)
                .orElse(null);

        // 둘 다 상대 경로인 상태에서 비교해야 정확함
        if (relativePath.equals(currentPath)) {
            return;
        }

        // 3. 파일 조회 (상대 경로로 조회)
        File newProfileImage = fileRepository.findByFilePath(relativePath)
                .orElseThrow(() -> new NotFoundException("PROFILE_IMAGE_NOT_FOUND"));

        user.updateProfileImage(newProfileImage);
    }
}