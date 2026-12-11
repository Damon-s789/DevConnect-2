package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.Project;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class ProjectResponseDTO {

    private Long id;
    private String projectTitle;
    private String description;
    private String githubUrl;
    private Long ownerId;
    private String ownerName;
    private List<String> techStack;
    private List<ProjectMemberResponseDTO> members;
    private LocalDateTime createdAt;

    public ProjectResponseDTO() {}

    public static ProjectResponseDTO from(Project project) {
        ProjectResponseDTO dto = new ProjectResponseDTO();
        dto.id = project.getProjectId();
        dto.projectTitle = project.getProjectTitle();
        dto.description = project.getDescription();
        dto.githubUrl = project.getGithubUrl();
        if (project.getOwner() != null) {
            dto.ownerId = project.getOwner().getDeveloperId();
            dto.ownerName = project.getOwner().getName();
        }
        if (project.getTechStack() != null) {
            dto.techStack = project.getTechStack()
                    .stream()
                    .map(skill -> skill.getName())
                    .distinct()
                    .sorted()
                    .collect(Collectors.toList());
        } else {
            dto.techStack = List.of();
        }
        if (project.getMembers() != null) {
            dto.members = project.getMembers()
                    .stream()
                    .map(ProjectMemberResponseDTO::from)
                    .sorted(Comparator.comparing(
                            ProjectMemberResponseDTO::getDeveloperId,
                            Comparator.nullsLast(Comparator.naturalOrder())))
                    .collect(Collectors.toList());
        } else {
            dto.members = List.of();
        }
        dto.createdAt = project.getCreatedAt();
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getProjectTitle() {
        return projectTitle;
    }

    public void setProjectTitle(String projectTitle) {
        this.projectTitle = projectTitle;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getGithubUrl() {
        return githubUrl;
    }

    public void setGithubUrl(String githubUrl) {
        this.githubUrl = githubUrl;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }

    public List<String> getTechStack() {
        return techStack;
    }

    public void setTechStack(List<String> techStack) {
        this.techStack = techStack;
    }

    public List<ProjectMemberResponseDTO> getMembers() {
        return members;
    }

    public void setMembers(List<ProjectMemberResponseDTO> members) {
        this.members = members;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
