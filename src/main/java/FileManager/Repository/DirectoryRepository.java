// File: FileManager/Repository/DirectoryRepository.java
package FileManager.Repository;

import FileManager.Entity.Directory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DirectoryRepository extends JpaRepository<Directory, Long> {
}
