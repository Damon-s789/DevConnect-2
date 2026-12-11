package com.devconnect.DevConnect.dto.project;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

import java.util.List;

/**
 * Partial update DTO for PATCH /api/v1/projects/{id}.
 * Null fields (whether omitted in JSON or explicitly set to null) leave existing values unchanged.
 */
public class PatchProjectRequestDTO {

    @Pattern(regexp = ".*\\S.*", flags = Pattern.Flag.DOTALL, message = "Project title must not be blank")
    @Size(min = 2, max = 150, message = "Project title must be between 2 and 150 characters")
    private String projectTitle;

    @Pattern(regexp = ".*\\S.*", flags = Pattern.Flag.DOTALL, message = "Description must not be blank")
    @Size(max = 2000, message = "Description must not exceed 2000 characters")
    private String description;

    @Positive(message = "Owner ID must be a positive number")
    private Long ownerId;

    @URL(message = "Please enter a valid GitHub URL")
    private String githubUrl;

    private List<@NotBlank(message = "Tech stack skill must not be blank") @Size(max = 100, message = "Skill name must not exceed 100 characters") String> techStack;

    private List<@NotNull(message = "Project member must not be null") @Valid ProjectMemberRequestDTO> members;

    public PatchProjectRequestDTO() {}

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

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }

    public String getGithubUrl() {
        return githubUrl;
    }

    public void setGithubUrl(String githubUrl) {
        this.githubUrl = githubUrl;
    }

    public List<String> getTechStack() {
        return techStack;
    }

    public void setTechStack(List<String> techStack) {
        this.techStack = techStack;
    }

    public List<ProjectMemberRequestDTO> getMembers() {
        return members;
    }

    public void setMembers(List<ProjectMemberRequestDTO> members) {
        this.members = members;
    }
}
