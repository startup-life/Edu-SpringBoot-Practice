package kr.adapterz.springboot.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import static lombok.AccessLevel.PROTECTED;

@Entity
@Getter
@Table(name = "files")
@NoArgsConstructor(access = PROTECTED)
public class File {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String filePath = "/public/images/default.jpg";;

    @Column(name="file_category", nullable = false)
    @Enumerated(EnumType.STRING)
    private FileCategory fileCategory;

    @Column(name="uploader_id")
    private Long uploaderId;  // 업로더 추적용 (nullable)

    // Constructor
    public File(String filePath, FileCategory fileCategory, Long uploaderId) {
        this.filePath = filePath;
        this.fileCategory = fileCategory;
        this.uploaderId = uploaderId;
    }

    // Factory Methods
    public static File createProfileImage(String filePath, Long uploaderId) {
        return new File(filePath, FileCategory.PROFILE_IMAGE, uploaderId);
    }
}