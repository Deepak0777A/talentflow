package com.talentflow.user_service.controller;

import jakarta.validation.Valid;
import com.talentflow.user_service.dtos.ProfileCreateDTO;
import com.talentflow.user_service.dtos.ProfileResponseDTO;
import com.talentflow.user_service.dtos.SkillDTO;
import com.talentflow.user_service.dtos.UserSkillDTO;
import com.talentflow.user_service.service.IUserService;
import com.talentflow.user_service.storage.FileStorageService;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Paths;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private static final String SELF_OR_ADMIN = "authentication.name == #userId.toString() or hasRole('ADMIN')";

    private final IUserService userService;
    private final FileStorageService fileStorageService;

    public UserController(IUserService userService, FileStorageService fileStorageService) {
        this.userService = userService;
        this.fileStorageService = fileStorageService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<ProfileResponseDTO> getAllUsers() {
        return userService.getAllUsers();
    }

    @GetMapping("/{userId}/profile")
    @PreAuthorize(SELF_OR_ADMIN)
    public ProfileResponseDTO getUserProfile(@PathVariable Long userId) {
        return userService.getUserProfile(userId);
    }

    @PostMapping("/{userId}/profile")
    @PreAuthorize(SELF_OR_ADMIN)
    public ResponseEntity<ProfileResponseDTO> createUserProfile(
            @PathVariable Long userId,
            @Valid @RequestBody ProfileCreateDTO profileCreateDTO) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(userService.createUserProfile(userId, profileCreateDTO));
    }

    @PutMapping("/{userId}/profile")
    @PreAuthorize(SELF_OR_ADMIN)
    public ProfileResponseDTO updateUserProfile(
            @PathVariable Long userId,
            @Valid @RequestBody ProfileCreateDTO profileCreateDTO) {
        return userService.updateUserProfile(userId, profileCreateDTO);
    }

    @GetMapping("/{userId}/skills")
    @PreAuthorize(SELF_OR_ADMIN)
    public List<SkillDTO> getUserSkills(@PathVariable Long userId) {
        return userService.getUserSkills(userId);
    }

    @PostMapping("/{userId}/skills")
    @PreAuthorize(SELF_OR_ADMIN)
    public ResponseEntity<SkillDTO> addSkillToUser(@PathVariable Long userId,
                                                    @RequestBody UserSkillDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.addSkill(userId, dto));
    }

    @DeleteMapping("/{userId}/skills/{skillId}")
    @PreAuthorize(SELF_OR_ADMIN)
    public void deleteSkillFromUser(@PathVariable Long userId,
                                    @PathVariable Long skillId) {
        userService.removeSkillFromUser(userId, skillId);
    }

    @PostMapping(value = "/{userId}/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize(SELF_OR_ADMIN)
    public ProfileResponseDTO uploadAvatar(@PathVariable Long userId, @RequestParam("file") MultipartFile file) {
        return userService.uploadAvatar(userId, file);
    }

    @GetMapping("/{userId}/avatar")
    public ResponseEntity<Resource> downloadAvatar(@PathVariable Long userId) {
        String path = userService.getAvatarPath(userId);
        Resource resource = fileStorageService.loadAsResource(path);
        String filename = Paths.get(path).getFileName().toString();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"")
                .body(resource);
    }

    @GetMapping("/skills")
    public List<SkillDTO> getAllSkills() {
        return userService.getAllSkills();
    }

    @PostMapping("/skills")
    public ResponseEntity<SkillDTO> createSkill(@RequestBody Map<String, String> body) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(userService.createSkill(body.get("name")));
    }
}
