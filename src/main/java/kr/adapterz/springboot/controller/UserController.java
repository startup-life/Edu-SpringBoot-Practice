package kr.adapterz.springboot.controller;

import jakarta.validation.Valid;
import kr.adapterz.springboot.dto.UserRequestDto;
import kr.adapterz.springboot.dto.UserResponseDto;
import kr.adapterz.springboot.response.ApiResponse;
import kr.adapterz.springboot.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping
    public ApiResponse<UserResponseDto> createUser(
            @Valid @RequestBody UserRequestDto request
    ) {
        UserResponseDto result = userService.createUser(request);
        return ApiResponse.of("USER_CREATED", result);
    }

    @GetMapping("/{userId}")
    public ApiResponse<UserResponseDto> getUser(@PathVariable Long userId) {
        UserResponseDto result = userService.getUser(userId);
        return ApiResponse.of("USER_RETRIEVED", result);
    }

    @PutMapping("/{userId}")
    public ApiResponse<UserResponseDto> updateNickname(
            @PathVariable Long userId,
            @Valid @RequestBody UserRequestDto request
    ) {
        UserResponseDto result = userService.updateNickname(userId, request);
        return ApiResponse.of("NICKNAME_UPDATED", result);
    }

    @DeleteMapping("/{userId}")
    public ApiResponse<Void> deleteUser(@PathVariable Long userId) {
        userService.deleteUser(userId);
        return ApiResponse.of("USER_DELETED", null);
    }
}