package kr.adapterz.springboot.repository;

import kr.adapterz.springboot.entity.File;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FileRepository extends JpaRepository<File, Long> {
    Optional<File> findByFilePath(String filePath);
}