package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
import com.devconnect.DevConnect.exception.BadRequestException;
import com.devconnect.DevConnect.exception.DuplicateResourceException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import com.devconnect.DevConnect.service.Impl.DeveloperServiceImpl;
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
class DeveloperServiceImplTest {

    @Mock
    private DeveloperRepository developerRepository;

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private SkillRepository skillRepository;

    private DeveloperServiceImpl developerService;

    @BeforeEach
    void setUp() throws Exception {
        Class<?> helperClass = Class.forName("com.devconnect.DevConnect.service.Impl.SkillLookupHelper");
        Constructor<?> ctor = helperClass.getDeclaredConstructor(SkillRepository.class);
        ctor.setAccessible(true);
        Object skillLookupHelper = ctor.newInstance(skillRepository);

        Constructor<DeveloperServiceImpl> serviceCtor = DeveloperServiceImpl.class
                .getDeclaredConstructor(DeveloperRepository.class, ProjectRepository.class, helperClass);
        developerService = serviceCtor.newInstance(developerRepository, projectRepository, skillLookupHelper);
    }

    @Test
    void createDeveloper_persistsYearsOfExperienceAndSkills() {
        CreateDeveloperRequestDTO dto = new CreateDeveloperRequestDTO();
        dto.setName("Ada Lovelace");
        dto.setEmail("ada@devconnect.io");
        dto.setPhoneNumber("+14155550101");
        dto.setBio("Systems engineer");
        dto.setGithubUrl("https://github.com/ada");
        dto.setLinkedInUrl("https://linkedin.com/in/ada");
        dto.setYearsOfExperience(5.5);
        dto.setSkills(List.of("Java", "Spring Boot"));

        Skill javaSkill = new Skill("Java", "General");
        Skill springSkill = new Skill("Spring Boot", "General");

        when(developerRepository.existsByEmailOrPhoneNumber(dto.getEmail(), dto.getPhoneNumber())).thenReturn(false);
        when(skillRepository.findByLowerNames(anyCollection())).thenReturn(List.of(javaSkill));
        when(skillRepository.saveAll(anyList())).thenReturn(List.of(springSkill));
        when(developerRepository.saveAndFlush(any(Developer.class))).thenAnswer(inv -> {
            Developer saved = inv.getArgument(0);
            saved.setDeveloperId(1L);
            return saved;
        });

        DeveloperResponseDTO response = developerService.createDeveloper(dto);

        assertEquals(1L, response.getId());
        assertEquals("Ada Lovelace", response.getName());
        assertEquals(5.5, response.getYearsOfExperience());
        assertEquals(List.of("Java", "Spring Boot"), response.getSkills());
        assertEquals(0, response.getActiveProjectCount());
    }

    @Test
    void createDeveloper_duplicateEmailOrPhone_throwsDuplicateResourceException() {
        CreateDeveloperRequestDTO dto = new CreateDeveloperRequestDTO();
        dto.setEmail("ada@devconnect.io");
        dto.setPhoneNumber("+14155550101");

        when(developerRepository.existsByEmailOrPhoneNumber(dto.getEmail(), dto.getPhoneNumber())).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> developerService.createDeveloper(dto));
        verify(developerRepository, never()).saveAndFlush(any());
    }

    @Test
    void getDeveloperById_unknownId_throwsResourceNotFoundException() {
        when(developerRepository.findByIdWithSkills(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> developerService.getDeveloperById(99L));
    }

    @Test
    void updateDeveloper_patchOnlyModifiesSuppliedFields() {
        Developer existing = new Developer("Ada", "ada@devconnect.io", "+14155550101");
        existing.setDeveloperId(1L);
        existing.setBio("Original bio");
        existing.setYearsOfExperience(4.0);
        existing.setGitHubURL("https://github.com/ada");
        existing.setSkills(List.of(new Skill("Java", "General")));

        PatchDeveloperRequestDTO patch = new PatchDeveloperRequestDTO();
        patch.setBio("Updated bio");
        patch.setYearsOfExperience(5.0);

        when(developerRepository.findByIdWithSkills(1L)).thenReturn(Optional.of(existing));
        when(developerRepository.saveAndFlush(any(Developer.class))).thenAnswer(inv -> inv.getArgument(0));
        when(projectRepository.countProjectsByOwnerIds(List.of(1L))).thenReturn(List.<Object[]>of(new Object[]{1L, 2L}));

        DeveloperResponseDTO response = developerService.updateDeveloper(1L, patch);

        assertEquals("Ada", response.getName());
        assertEquals("ada@devconnect.io", response.getEmail());
        assertEquals("Updated bio", response.getBio());
        assertEquals(5.0, response.getYearsOfExperience());
        assertEquals(List.of("Java"), response.getSkills());
        assertEquals(2, response.getActiveProjectCount());
    }

    @Test
    void replaceDeveloper_clearsOptionalFieldsWhenNull() {
        Developer existing = new Developer("Ada", "ada@devconnect.io", "+14155550101");
        existing.setDeveloperId(1L);
        existing.setBio("Original bio");
        existing.setGitHubURL("https://github.com/ada");
        existing.setSkills(List.of(new Skill("Java", "General")));

        UpdateDeveloperRequestDTO update = new UpdateDeveloperRequestDTO();
        update.setName("Ada Updated");
        update.setEmail("ada2@devconnect.io");
        update.setPhoneNumber("+14155550102");
        update.setBio("New bio");
        update.setYearsOfExperience(7.0);

        when(developerRepository.findByIdWithSkills(1L)).thenReturn(Optional.of(existing));
        when(developerRepository.existsByEmailAndDeveloperIdNot("ada2@devconnect.io", 1L)).thenReturn(false);
        when(developerRepository.existsByPhoneNumberAndDeveloperIdNot("+14155550102", 1L)).thenReturn(false);
        when(developerRepository.saveAndFlush(any(Developer.class))).thenAnswer(inv -> inv.getArgument(0));
        when(projectRepository.countProjectsByOwnerIds(List.of(1L))).thenReturn(List.of());

        DeveloperResponseDTO response = developerService.replaceDeveloper(1L, update);

        assertEquals("Ada Updated", response.getName());
        assertNull(response.getGithubUrl());
        assertTrue(response.getSkills().isEmpty());
    }

    @Test
    void getDevelopersBySkill_blankSkill_throwsBadRequestException() {
        assertThrows(BadRequestException.class, () -> developerService.getDevelopersBySkill("   ", null, null));
    }
}
