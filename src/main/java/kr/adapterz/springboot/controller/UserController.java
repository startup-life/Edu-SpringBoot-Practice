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
}