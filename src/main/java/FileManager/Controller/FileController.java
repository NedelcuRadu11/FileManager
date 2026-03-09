// File: FileManager/Controller/FileController.java
package FileManager.Controller;

import FileManager.Entity.Directory;
import FileManager.Entity.FileEntity;
import FileManager.Entity.User;
import FileManager.Service.FileStorageService;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Controller
public class FileController {

    private final FileStorageService fileStorageService;

    public FileController(FileStorageService fileStorageService) {
        this.fileStorageService = fileStorageService;
    }

    @GetMapping("/")
    public String home(Model model, @RequestParam(required = false) Long dirId) {
        List<Directory> directories = fileStorageService.getAllDirectories();
        model.addAttribute("directories", directories);

        if (dirId != null) {
            List<FileEntity> files = fileStorageService.getFilesByDirectory(dirId);
            model.addAttribute("files", files);
            model.addAttribute("selectedDir", dirId);

            Directory selectedDirectory = fileStorageService.getDirectoryById(dirId);
            model.addAttribute("selectedDirectory", selectedDirectory);
        }

        List<User> users = fileStorageService.getAllUsers();
        model.addAttribute("users", users);

        return "index";
    }

    @PostMapping("/upload")
    public String uploadFiles(@RequestParam("files") MultipartFile[] files,
                              @RequestParam("usernameInput") String usernameInput,
                              @RequestParam("usernameSelect") String usernameSelect,
                              @RequestParam(value = "directoryId", required = false) Long directoryId,
                              @RequestParam(value = "newDirectoryName", required = false) String newDirectoryName,
                              Model model) {

        String username = null;

        boolean inputIsEmpty = (usernameInput == null || usernameInput.trim().isEmpty());
        boolean selectIsEmpty = (usernameSelect == null || usernameSelect.trim().isEmpty());

        if (!inputIsEmpty && !selectIsEmpty) {
            model.addAttribute("error", "Alegeți fie un nume din lista, fie introduceți unul nou, nu ambele.");
            return "redirect:/";
        } else if (inputIsEmpty && selectIsEmpty) {
            model.addAttribute("error", "Trebuie să introduceți sau să selectați un nume de utilizator.");
            return "redirect:/";
        } else if (!inputIsEmpty) {
            if (fileStorageService.getAllUsers().stream().anyMatch(u -> u.getUsername().equals(usernameInput.trim()))) {
                model.addAttribute("error", "Numele utilizatorului există deja. Selectați-l din listă.");
                return "redirect:/";
            }
            username = usernameInput.trim();
        } else {
            username = usernameSelect.trim();
        }

        if (newDirectoryName != null && !newDirectoryName.trim().isEmpty()) {
            Directory newDir = fileStorageService.createDirectory(newDirectoryName.trim(), username);
            directoryId = newDir.getId();
        }

        for (MultipartFile file : files) {
            if (!file.isEmpty()) {
                try {
                    fileStorageService.storeFile(file, username, directoryId);
                } catch (Exception e) {
                    model.addAttribute("error", "Eroare la încărcarea fișierului: " + file.getOriginalFilename());
                    return "redirect:/";
                }
            }
        }

        return "redirect:/";
    }

    @GetMapping("/download/{fileId}")
    public ResponseEntity<Resource> downloadFile(@PathVariable Long fileId) throws IOException {
        Resource resource = fileStorageService.loadFileAsResource(fileId);
        String filename = resource.getFilename();
        if (filename == null) filename = "file";

        String encodedFilename = URLEncoder.encode(filename, StandardCharsets.UTF_8);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + encodedFilename + "\"")
                .body(resource);
    }

    @PostMapping("/deleteFile/{fileId}")
    public String deleteFile(@PathVariable Long fileId) {
        fileStorageService.deleteFile(fileId);
        return "redirect:/";
    }

    @PostMapping("/deleteDirectory/{directoryId}")
    public String deleteDirectory(@PathVariable Long directoryId) {
        fileStorageService.deleteDirectory(directoryId);
        return "redirect:/";
    }
}
