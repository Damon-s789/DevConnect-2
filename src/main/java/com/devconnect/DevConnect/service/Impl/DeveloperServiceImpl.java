package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
import com.devconnect.DevConnect.exception.BadRequestException;
import com.devconnect.DevConnect.exception.DuplicateResourceException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;
    private final ProjectRepository projectRepository;
    private final SkillLookupHelper skillLookupHelper;

    public DeveloperServiceImpl(
            DeveloperRepository developerRepository,
            ProjectRepository projectRepository,
            SkillLookupHelper skillLookupHelper) {
        this.developerRepository = developerRepository;
        this.projectRepository = projectRepository;
        this.skillLookupHelper = skillLookupHelper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getAllDevelopers() {
        List<Developer> developers = developerRepository.findAllWithSkills();
        developers.sort(Comparator.comparing(Developer::getDeveloperId));
        return toResponseDTOs(developers);
    }

    @Override
    @Transactional(readOnly = true)
    public DeveloperResponseDTO getDeveloperById(Long developerId) {
        Developer developer = developerRepository.findByIdWithSkills(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer not found with id: " + developerId));
        Map<Long, Integer> counts = loadActiveProjectCounts(List.of(developer));
        return DeveloperResponseDTO.from(developer, counts.getOrDefault(developerId, 0));
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getDevelopersBySkill(String skill, String name, Integer count) {
        if (skill == null || skill.isBlank()) {
            throw new BadRequestException("Skill query parameter must not be blank");
        }
        if (count != null && count <= 0) {
            throw new BadRequestException("Count parameter must be greater than 0");
        }

        List<Developer> developers = developerRepository.getDeveloperBySkill(skill.trim());

        if (name != null && !name.isBlank()) {
            String normalizedName = name.trim().toLowerCase(Locale.ROOT);
            developers = developers.stream()
                    .filter(dev -> dev.getName() != null
                            && dev.getName().toLowerCase(Locale.ROOT).contains(normalizedName))
                    .collect(Collectors.toList());
        }

        developers.sort(Comparator.comparing(Developer::getDeveloperId));

        if (count != null && developers.size() > count) {
            developers = developers.subList(0, count);
        }

        return toResponseDTOs(developers);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO createDeveloper(CreateDeveloperRequestDTO createDeveloperRequestDTO) {
        if (developerRepository.existsByEmailOrPhoneNumber(
                createDeveloperRequestDTO.getEmail(),
                createDeveloperRequestDTO.getPhoneNumber())) {
            throw new DuplicateResourceException("A developer with the given email or phone number already exists");
        }

        Developer newDeveloper = new Developer();
        newDeveloper.setName(createDeveloperRequestDTO.getName());
        newDeveloper.setEmail(createDeveloperRequestDTO.getEmail());
        newDeveloper.setPhoneNumber(createDeveloperRequestDTO.getPhoneNumber());
        newDeveloper.setBio(createDeveloperRequestDTO.getBio());
        newDeveloper.setLinkedInURL(createDeveloperRequestDTO.getLinkedInUrl());
        newDeveloper.setGitHubURL(createDeveloperRequestDTO.getGithubUrl());
        newDeveloper.setYearsOfExperience(createDeveloperRequestDTO.getYearsOfExperience());

        if (createDeveloperRequestDTO.getSkills() != null) {
            newDeveloper.setSkills(skillLookupHelper.resolveSkills(createDeveloperRequestDTO.getSkills()));
        }

        Developer savedDeveloper = developerRepository.saveAndFlush(newDeveloper);
        return DeveloperResponseDTO.from(savedDeveloper, 0);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO replaceDeveloper(Long developerId, UpdateDeveloperRequestDTO dto) {
        Developer developer = developerRepository.findByIdWithSkills(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer not found with id: " + developerId));

        validateUniqueConstraintsOnUpdate(developerId, dto.getEmail(), dto.getPhoneNumber());

        developer.setName(dto.getName());
        developer.setEmail(dto.getEmail());
        developer.setPhoneNumber(dto.getPhoneNumber());
        developer.setBio(dto.getBio());
        developer.setGitHubURL(dto.getGithubUrl());
        developer.setLinkedInURL(dto.getLinkedInUrl());
        developer.setYearsOfExperience(dto.getYearsOfExperience());
        developer.setSkills(skillLookupHelper.resolveSkills(dto.getSkills()));

        Developer savedDeveloper = developerRepository.saveAndFlush(developer);
        Map<Long, Integer> counts = loadActiveProjectCounts(List.of(savedDeveloper));
        return DeveloperResponseDTO.from(savedDeveloper, counts.getOrDefault(developerId, 0));
    }

    @Override
    @Transactional
    public DeveloperResponseDTO updateDeveloper(Long developerId, PatchDeveloperRequestDTO dto) {
        Developer developer = developerRepository.findByIdWithSkills(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer not found with id: " + developerId));

        validateUniqueConstraintsOnUpdate(developerId, dto.getEmail(), dto.getPhoneNumber());

        if (dto.getName() != null) {
            developer.setName(dto.getName());
        }
        if (dto.getEmail() != null) {
            developer.setEmail(dto.getEmail());
        }
        if (dto.getPhoneNumber() != null) {
            developer.setPhoneNumber(dto.getPhoneNumber());
        }
        if (dto.getBio() != null) {
            developer.setBio(dto.getBio());
        }
        if (dto.getGithubUrl() != null) {
            developer.setGitHubURL(dto.getGithubUrl());
        }
        if (dto.getLinkedInUrl() != null) {
            developer.setLinkedInURL(dto.getLinkedInUrl());
        }
        if (dto.getYearsOfExperience() != null) {
            developer.setYearsOfExperience(dto.getYearsOfExperience());
        }
        if (dto.getSkills() != null) {
            developer.setSkills(skillLookupHelper.resolveSkills(dto.getSkills()));
        }

        Developer savedDeveloper = developerRepository.saveAndFlush(developer);
        Map<Long, Integer> counts = loadActiveProjectCounts(List.of(savedDeveloper));
        return DeveloperResponseDTO.from(savedDeveloper, counts.getOrDefault(developerId, 0));
    }

    private void validateUniqueConstraintsOnUpdate(Long developerId, String email, String phoneNumber) {
        if (email != null && developerRepository.existsByEmailAndDeveloperIdNot(email, developerId)) {
            throw new DuplicateResourceException("A developer with email '" + email + "' already exists");
        }
        if (phoneNumber != null && developerRepository.existsByPhoneNumberAndDeveloperIdNot(phoneNumber, developerId)) {
            throw new DuplicateResourceException("A developer with phone number '" + phoneNumber + "' already exists");
        }
    }

    private List<DeveloperResponseDTO> toResponseDTOs(List<Developer> developers) {
        if (developers.isEmpty()) {
            return List.of();
        }
        Map<Long, Integer> countsByDeveloperId = loadActiveProjectCounts(developers);
        return developers.stream()
                .map(dev -> DeveloperResponseDTO.from(
                        dev,
                        countsByDeveloperId.getOrDefault(dev.getDeveloperId(), 0)))
                .collect(Collectors.toList());
    }

    private Map<Long, Integer> loadActiveProjectCounts(List<Developer> developers) {
        if (developers.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = developers.stream()
                .map(Developer::getDeveloperId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        if (ids.isEmpty()) {
            return Map.of();
        }
        Map<Long, Integer> counts = new HashMap<>();
        for (Object[] row : projectRepository.countProjectsByOwnerIds(ids)) {
            Long ownerId = (Long) row[0];
            Long count = (Long) row[1];
            counts.put(ownerId, count.intValue());
        }
        return counts;
    }
}
