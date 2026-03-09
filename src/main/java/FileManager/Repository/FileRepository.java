// File: FileManager/Repository/FileRepository.java
package FileManager.Repository;

import FileManager.Entity.FileEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FileRepository extends JpaRepository<FileEntity, Long> {
    List<FileEntity> findByDirectoryId(Long directoryId);
}
