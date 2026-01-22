package kr.adapterz.springboot.repository;

import kr.adapterz.springboot.entity.User;

import java.util.Optional;

public interface UserQueryRepository {
    Optional<User> findByEmailWithProfileImage(String email);
    Optional<User> findByIdWithProfileImage(Long id);
}