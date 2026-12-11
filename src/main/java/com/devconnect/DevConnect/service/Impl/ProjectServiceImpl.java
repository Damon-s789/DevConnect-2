package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.project.*;
import com.devconnect.DevConnect.exception.BadRequestException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectMemberRole;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;
    private final SkillLookupHelper skillLookupHelper;

    public ProjectServiceImpl(
            ProjectRepository projectRepository,
            DeveloperRepository developerRepository,
            SkillLookupHelper skillLookupHelper) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
        this.skillLookupHelper = skillLookupHelper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getAllProjects() {
        List<Project> projects = projectRepository.findAllWithOwnerAndTechStack();
        return toSortedResponseDTOs(projects);
    }

    @Override
    @Transactional(readOnly = true)
    public ProjectResponseDTO getProjectById(Long id) {
        Project project = findProjectWithAssociationsOrThrow(id);
        return ProjectResponseDTO.from(project);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            throw new BadRequestException("Skill query parameter must not be blank");
        }
        List<Project> projects = projectRepository.findByTechStackSkillName(skill.trim());
        return toSortedResponseDTOs(projects);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsByDeveloperId(Long developerId) {
        if (!developerRepository.existsById(developerId)) {
            throw new ResourceNotFoundException("Developer not found with id: " + developerId);
        }
        List<Project> projects = projectRepository.findByDeveloperId(developerId);
        return toSortedResponseDTOs(projects);
    }

    @Override
    @Transactional
    public ProjectResponseDTO createProject(CreateProjectRequestDTO dto) {
        Developer owner = findDeveloperOrThrow(dto.getOwnerId());

        Project project = new Project();
        project.setProjectTitle(dto.getProjectTitle());
        project.setDescription(dto.getDescription());
        project.setGithubUrl(dto.getGithubUrl());
        project.setOwner(owner);
        project.setTechStack(skillLookupHelper.resolveSkills(dto.getTechStack()));

        synchronizeMembers(project, owner, dto.getMembers());

        Project savedProject = projectRepository.saveAndFlush(project);
        return ProjectResponseDTO.from(savedProject);
    }

    @Override
    @Transactional
    public ProjectResponseDTO replaceProject(Long id, UpdateProjectRequestDTO dto) {
        Project project = findProjectWithAssociationsOrThrow(id);
        Developer owner = findDeveloperOrThrow(dto.getOwnerId());

        project.setProjectTitle(dto.getProjectTitle());
        project.setDescription(dto.getDescription());
        project.setGithubUrl(dto.getGithubUrl());
        project.setOwner(owner);
        project.setTechStack(skillLookupHelper.resolveSkills(dto.getTechStack()));

        synchronizeMembers(project, owner, dto.getMembers());

        Project savedProject = projectRepository.saveAndFlush(project);
        return ProjectResponseDTO.from(savedProject);
    }

    @Override
    @Transactional
    public ProjectResponseDTO updateProject(Long id, PatchProjectRequestDTO dto) {
        Project project = findProjectWithAssociationsOrThrow(id);

        if (dto.getProjectTitle() != null) {
            project.setProjectTitle(dto.getProjectTitle());
        }
        if (dto.getDescription() != null) {
            project.setDescription(dto.getDescription());
        }
        if (dto.getGithubUrl() != null) {
            project.setGithubUrl(dto.getGithubUrl());
        }
        if (dto.getTechStack() != null) {
            project.setTechStack(skillLookupHelper.resolveSkills(dto.getTechStack()));
        }

        Developer previousOwner = project.getOwner();
        Developer targetOwner = previousOwner;
        if (dto.getOwnerId() != null) {
            targetOwner = findDeveloperOrThrow(dto.getOwnerId());
            project.setOwner(targetOwner);
        }

        if (dto.getMembers() != null) {
            synchronizeMembers(project, targetOwner, dto.getMembers());
        } else if (dto.getOwnerId() != null && !targetOwner.getDeveloperId().equals(previousOwner.getDeveloperId())) {
            transferOwnerMembership(project, previousOwner, targetOwner);
        }

        Project savedProject = projectRepository.saveAndFlush(project);
        return ProjectResponseDTO.from(savedProject);
    }

    private Project findProjectWithAssociationsOrThrow(Long id) {
        Project project = projectRepository.findByIdWithOwnerAndTechStack(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + id));
        projectRepository.fetchMembersForProjects(List.of(project));
        return project;
    }

    private Developer findDeveloperOrThrow(Long developerId) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer not found with id: " + developerId));
    }

    private List<ProjectResponseDTO> toSortedResponseDTOs(List<Project> projects) {
        if (projects.isEmpty()) {
            return List.of();
        }
        // Hydrate members + member.developer in a second query inside the same session
        // to avoid MultipleBagFetchException and N+1 queries.
        projectRepository.fetchMembersForProjects(projects);
        projects.sort(Comparator.comparing(Project::getProjectId));
        return projects.stream()
                .map(ProjectResponseDTO::from)
                .collect(Collectors.toList());
    }

    private void synchronizeMembers(
            Project project,
            Developer owner,
            List<ProjectMemberRequestDTO> requestedMembers) {
        Map<Long, ProjectMemberRole> desiredRolesByDevId = new LinkedHashMap<>();
        desiredRolesByDevId.put(owner.getDeveloperId(), ProjectMemberRole.OWNER);

        if (requestedMembers != null) {
            Set<Long> seenRequestedIds = new HashSet<>();
            for (ProjectMemberRequestDTO memberDTO : requestedMembers) {
                Long devId = memberDTO.getDeveloperId();
                if (!seenRequestedIds.add(devId)) {
                    throw new BadRequestException("Duplicate member developerId in request: " + devId);
                }
                if (devId.equals(owner.getDeveloperId())) {
                    if (memberDTO.getRole() != ProjectMemberRole.OWNER) {
                        throw new BadRequestException("Project owner must have the OWNER role");
                    }
                    continue;
                }
                if (memberDTO.getRole() == ProjectMemberRole.OWNER) {
                    throw new BadRequestException("Only the project owner can hold the OWNER role");
                }
                desiredRolesByDevId.put(devId, memberDTO.getRole());
            }
        }

        Map<Long, Developer> developersById = new HashMap<>();
        developersById.put(owner.getDeveloperId(), owner);

        List<Long> additionalIds = desiredRolesByDevId.keySet().stream()
                .filter(id -> !id.equals(owner.getDeveloperId()))
                .collect(Collectors.toList());
        if (!additionalIds.isEmpty()) {
            for (Developer dev : developerRepository.findAllById(additionalIds)) {
                developersById.put(dev.getDeveloperId(), dev);
            }
            for (Long missingCheckId : additionalIds) {
                if (!developersById.containsKey(missingCheckId)) {
                    throw new ResourceNotFoundException("Developer not found with id: " + missingCheckId);
                }
            }
        }

        Map<Long, ProjectMember> existingByDevId = new HashMap<>();
        for (ProjectMember existing : project.getMembers()) {
            if (existing.getDeveloper() != null) {
                existingByDevId.put(existing.getDeveloper().getDeveloperId(), existing);
            }
        }

        project.getMembers().removeIf(member ->
                member.getDeveloper() == null
                        || !desiredRolesByDevId.containsKey(member.getDeveloper().getDeveloperId()));

        for (Map.Entry<Long, ProjectMemberRole> entry : desiredRolesByDevId.entrySet()) {
            Long devId = entry.getKey();
            ProjectMemberRole role = entry.getValue();
            ProjectMember existing = existingByDevId.get(devId);
            if (existing != null) {
                existing.setRole(role);
            } else {
                project.getMembers().add(new ProjectMember(developersById.get(devId), project, role));
            }
        }
    }

    private void transferOwnerMembership(Project project, Developer previousOwner, Developer newOwner) {
        ProjectMember newOwnerMember = null;
        for (ProjectMember member : project.getMembers()) {
            if (member.getDeveloper() == null) {
                continue;
            }
            Long memberDevId = member.getDeveloper().getDeveloperId();
            if (memberDevId.equals(previousOwner.getDeveloperId()) && member.getRole() == ProjectMemberRole.OWNER) {
                member.setRole(ProjectMemberRole.CONTRIBUTOR);
            }
            if (memberDevId.equals(newOwner.getDeveloperId())) {
                newOwnerMember = member;
            }
        }
        if (newOwnerMember != null) {
            newOwnerMember.setRole(ProjectMemberRole.OWNER);
        } else {
            project.getMembers().add(new ProjectMember(newOwner, project, ProjectMemberRole.OWNER));
        }
    }
}
