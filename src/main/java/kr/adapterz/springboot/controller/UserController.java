package kr.adapterz.springboot.controller;

import kr.adapterz.springboot.dto.UserRequestDto;
import kr.adapterz.springboot.dto.UserResponseDto;
import kr.adapterz.springboot.entity.User;
import kr.adapterz.springboot.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserRepository userRepository;

    @PostMapping
    @Transactional
    public UserResponseDto createUser(@RequestBody UserRequestDto request) {
        User user = new User(
                request.getEmail(),
                request.getPassword(),
                request.getNickname()
        );
        User savedUser = userRepository.save(user);
        return new UserResponseDto(savedUser);
    }

    @GetMapping("/{userId}")
    public UserResponseDto getUser(@PathVariable Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        return new UserResponseDto(user);
    }

    @PutMapping("/{userId}")
    @Transactional
    public UserResponseDto updateNickname(
            @PathVariable Long userId,
            @RequestBody UserRequestDto request
    ) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        user.changeNickname(request.getNickname());
        return new UserResponseDto(user);
    }

    @DeleteMapping("/{userId}")
    @Transactional
    public void deleteUser(@PathVariable Long userId) {
        userRepository.deleteById(userId);
    }
}