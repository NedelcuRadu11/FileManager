package FileManager.Service;

import FileManager.Entity.Directory;
import FileManager.Entity.FileEntity;
import FileManager.Entity.User;
import FileManager.Repository.DirectoryRepository;
import FileManager.Repository.FileRepository;
import FileManager.Repository.UserRepository;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class FileStorageService {

    private final FileRepository fileRepository;
    private final DirectoryRepository directoryRepository;
    private final UserRepository userRepository;

    // Directorul unde se stochează fișierele
    private final Path fileStorageLocation;

    public FileStorageService(FileRepository fileRepository,
                              DirectoryRepository directoryRepository,
                              UserRepository userRepository) throws IOException {
        this.fileRepository = fileRepository;
        this.directoryRepository = directoryRepository;
        this.userRepository = userRepository;

        this.fileStorageLocation = Paths.get("uploads").toAbsolutePath().normalize();
        Files.createDirectories(this.fileStorageLocation);  // creează folderul dacă nu există
    }

    // Metoda care returnează toate directoarele
    public List<Directory> getAllDirectories() {
        return directoryRepository.findAll();
    }

    // Metoda care returnează toate fișierele dintr-un director
    public List<FileEntity> getFilesByDirectory(Long dirId) {
        Optional<Directory> dirOpt = directoryRepository.findById(dirId);
        return dirOpt.map(Directory::getFiles).orElse(List.of());
    }

    // Metoda care returnează directorul după id
    public Directory getDirectoryById(Long dirId) {
        return directoryRepository.findById(dirId).orElse(null);
    }

    // Metoda care returnează toți utilizatorii
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    // Creează director nou și setează data creării + utilizatorul creator
    public Directory createDirectory(String directoryName, String username) {
        Directory directory = new Directory();
        directory.setName(directoryName);
        directory.setCreationDate(LocalDateTime.now());

        User user = userRepository.findByUsername(username).orElseGet(() -> {
            User newUser = new User();
            newUser.setUsername(username);
            return userRepository.save(newUser);
        });
        directory.setCreatedBy(user);

        return directoryRepository.save(directory);
    }

    // Salvează fișierul pe disc și creează entitatea FileEntity
    public void storeFile(MultipartFile file, String username, Long directoryId) throws IOException {
        String originalFilename = Path.of(file.getOriginalFilename()).getFileName().toString();

        // Salvare pe disc
        Path targetLocation = this.fileStorageLocation.resolve(originalFilename);
        Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);

        // Creare entitate FileEntity
        FileEntity fileEntity = new FileEntity();
        fileEntity.setFilename(originalFilename);
        fileEntity.setUploadDate(LocalDateTime.now());

        User user = userRepository.findByUsername(username).orElseGet(() -> {
            User newUser = new User();
            newUser.setUsername(username);
            return userRepository.save(newUser);
        });
        fileEntity.setUploadedBy(user);

        if (directoryId != null) {
            directoryRepository.findById(directoryId).ifPresent(fileEntity::setDirectory);
        }

        fileRepository.save(fileEntity);
    }

    // Încărcare fișier ca Resource (pentru download)
    public Resource loadFileAsResource(Long fileId) throws MalformedURLException {
        Optional<FileEntity> optionalFile = fileRepository.findById(fileId);
        if (optionalFile.isEmpty()) {
            throw new RuntimeException("Fișierul nu există cu id-ul: " + fileId);
        }

        FileEntity fileEntity = optionalFile.get();
        String filename = fileEntity.getFilename();

        Path filePath = fileStorageLocation.resolve(filename).normalize();
        Resource resource = new UrlResource(filePath.toUri());

        if (!resource.exists()) {
            throw new RuntimeException("Fișierul nu a fost găsit pe disc: " + filename);
        }

        return resource;
    }

    // Ștergere fișier din DB și disc
    public void deleteFile(Long fileId) {
        Optional<FileEntity> optionalFile = fileRepository.findById(fileId);
        if (optionalFile.isPresent()) {
            FileEntity fileEntity = optionalFile.get();
            Path filePath = fileStorageLocation.resolve(fileEntity.getFilename()).normalize();

            try {
                Files.deleteIfExists(filePath);
            } catch (IOException e) {
                e.printStackTrace();
            }

            fileRepository.deleteById(fileId);
        }
    }

    // Ștergere director (cascada șterge fișierele)
    public void deleteDirectory(Long directoryId) {
        directoryRepository.deleteById(directoryId);
    }
}
