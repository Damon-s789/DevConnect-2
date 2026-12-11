package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.dto.project.*;
import com.devconnect.DevConnect.exception.BadRequestException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectMemberRole;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import com.devconnect.DevConnect.service.Impl.ProjectServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Constructor;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProjectServiceImplTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private DeveloperRepository developerRepository;

    @Mock
    private SkillRepository skillRepository;

    private ProjectServiceImpl projectService;

    @BeforeEach
    void setUp() throws Exception {
        Class<?> helperClass = Class.forName("com.devconnect.DevConnect.service.Impl.SkillLookupHelper");
        Constructor<?> ctor = helperClass.getDeclaredConstructor(SkillRepository.class);
        ctor.setAccessible(true);
        Object skillLookupHelper = ctor.newInstance(skillRepository);

        Constructor<ProjectServiceImpl> serviceCtor = ProjectServiceImpl.class
                .getDeclaredConstructor(ProjectRepository.class, DeveloperRepository.class, helperClass);
        projectService = serviceCtor.newInstance(projectRepository, developerRepository, skillLookupHelper);
    }

    @Test
    void createProject_assignsOwnerAndMembersAndTechStack() {
        Developer owner = new Developer("Ada", "ada@devconnect.io", "+14155550101");
        owner.setDeveloperId(1L);
        Developer contributor = new Developer("Alan", "alan@devconnect.io", "+14155550102");
        contributor.setDeveloperId(2L);

        CreateProjectRequestDTO dto = new CreateProjectRequestDTO();
        dto.setProjectTitle("DevConnect");
        dto.setDescription("Collaboration platform");
        dto.setOwnerId(1L);
        dto.setGithubUrl("https://github.com/devconnect/core");
        dto.setTechStack(List.of("Java", "PostgreSQL"));
        dto.setMembers(List.of(new ProjectMemberRequestDTO(2L, ProjectMemberRole.CONTRIBUTOR)));

        when(developerRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(developerRepository.findAllById(List.of(2L))).thenReturn(List.of(contributor));
        when(skillRepository.findByLowerNames(anyCollection()))
                .thenReturn(List.of(new Skill("Java", "General"), new Skill("PostgreSQL", "General")));
        when(projectRepository.saveAndFlush(any(Project.class))).thenAnswer(inv -> {
            Project saved = inv.getArgument(0);
            saved.setProjectId(10L);
            return saved;
        });

        ProjectResponseDTO response = projectService.createProject(dto);

        assertEquals(10L, response.getId());
        assertEquals(1L, response.getOwnerId());
        assertEquals("Ada", response.getOwnerName());
        assertEquals(List.of("Java", "PostgreSQL"), response.getTechStack());
        assertEquals(2, response.getMembers().size());
        assertEquals(ProjectMemberRole.OWNER, response.getMembers().get(0).getRole());
        assertEquals(ProjectMemberRole.CONTRIBUTOR, response.getMembers().get(1).getRole());
    }

    @Test
    void createProject_unknownOwner_throwsResourceNotFoundException() {
        CreateProjectRequestDTO dto = new CreateProjectRequestDTO();
        dto.setProjectTitle("DevConnect");
        dto.setDescription("Collaboration platform");
        dto.setOwnerId(999L);

        when(developerRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> projectService.createProject(dto));
    }

    @Test
    void getProjectsByDeveloperId_unknownDeveloper_throwsResourceNotFoundException() {
        when(developerRepository.existsById(77L)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> projectService.getProjectsByDeveloperId(77L));
    }

    @Test
    void updateProject_patchLeavesOmittedFieldsIntact() {
        Developer owner = new Developer("Ada", "ada@devconnect.io", "+14155550101");
        owner.setDeveloperId(1L);

        Project existing = new Project();
        existing.setProjectId(5L);
        existing.setProjectTitle("Initial Title");
        existing.setDescription("Initial Description");
        existing.setGithubUrl("https://github.com/devconnect/initial");
        existing.setOwner(owner);
        existing.setTechStack(List.of(new Skill("Java", "General")));

        PatchProjectRequestDTO patch = new PatchProjectRequestDTO();
        patch.setDescription("Patched Description");

        when(projectRepository.findByIdWithOwnerAndTechStack(5L)).thenReturn(Optional.of(existing));
        when(projectRepository.fetchMembersForProjects(List.of(existing))).thenReturn(List.of(existing));
        when(projectRepository.saveAndFlush(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        ProjectResponseDTO response = projectService.updateProject(5L, patch);

        assertEquals("Initial Title", response.getProjectTitle());
        assertEquals("Patched Description", response.getDescription());
        assertEquals("https://github.com/devconnect/initial", response.getGithubUrl());
        assertEquals(List.of("Java"), response.getTechStack());
    }

    @Test
    void getProjectsBySkill_blankSkill_throwsBadRequestException() {
        assertThrows(BadRequestException.class, () -> projectService.getProjectsBySkill(" "));
    }

    @Test
    void updateProject_patchOmittedMembersPreservesExisting() {
        Developer owner = new Developer("Ada", "ada@devconnect.io", "+14155550101");
        owner.setDeveloperId(1L);
        Developer contributor = new Developer("Alan", "alan@devconnect.io", "+14155550102");
        contributor.setDeveloperId(2L);

        Project existing = new Project();
        existing.setProjectId(5L);
        existing.setProjectTitle("Initial Title");
        existing.setDescription("Initial Description");
        existing.setOwner(owner);
        existing.addMembers(List.of(
                new ProjectMember(owner, existing, ProjectMemberRole.OWNER),
                new ProjectMember(contributor, existing, ProjectMemberRole.CONTRIBUTOR)
        ));

        PatchProjectRequestDTO patch = new PatchProjectRequestDTO();
        patch.setDescription("Updated\nMultiline\nDescription");

        when(projectRepository.findByIdWithOwnerAndTechStack(5L)).thenReturn(Optional.of(existing));
        when(projectRepository.fetchMembersForProjects(List.of(existing))).thenReturn(List.of(existing));
        when(projectRepository.saveAndFlush(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        ProjectResponseDTO response = projectService.updateProject(5L, patch);

        assertEquals("Updated\nMultiline\nDescription", response.getDescription());
        assertEquals(2, response.getMembers().size());
    }

    @Test
    void updateProject_patchEmptyMembersKeepsOwnerOnly() {
        Developer owner = new Developer("Ada", "ada@devconnect.io", "+14155550101");
        owner.setDeveloperId(1L);
        Developer contributor = new Developer("Alan", "alan@devconnect.io", "+14155550102");
        contributor.setDeveloperId(2L);

        Project existing = new Project();
        existing.setProjectId(5L);
        existing.setProjectTitle("Initial Title");
        existing.setDescription("Initial Description");
        existing.setOwner(owner);
        existing.addMembers(List.of(
                new ProjectMember(owner, existing, ProjectMemberRole.OWNER),
                new ProjectMember(contributor, existing, ProjectMemberRole.CONTRIBUTOR)
        ));

        PatchProjectRequestDTO patch = new PatchProjectRequestDTO();
        patch.setMembers(List.of());

        when(projectRepository.findByIdWithOwnerAndTechStack(5L)).thenReturn(Optional.of(existing));
        when(projectRepository.fetchMembersForProjects(List.of(existing))).thenReturn(List.of(existing));
        when(projectRepository.saveAndFlush(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        ProjectResponseDTO response = projectService.updateProject(5L, patch);

        assertEquals(1, response.getMembers().size());
        assertEquals(1L, response.getMembers().get(0).getDeveloperId());
        assertEquals(ProjectMemberRole.OWNER, response.getMembers().get(0).getRole());
    }
}
