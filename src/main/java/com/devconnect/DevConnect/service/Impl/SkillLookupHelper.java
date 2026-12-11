package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
class SkillLookupHelper {

    private final SkillRepository skillRepository;

    SkillLookupHelper(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    /**
     * Resolves a list of skill names into persisted Skill entities in batch,
     * preserving uniqueness (case-insensitive) and avoiding per-skill N+1 queries.
     */
    List<Skill> resolveSkills(List<String> skillNames) {
        if (skillNames == null || skillNames.isEmpty()) {
            return new ArrayList<>();
        }

        Map<String, String> normalizedNames = new LinkedHashMap<>();
        for (String rawName : skillNames) {
            if (rawName == null) {
                continue;
            }
            String trimmed = rawName.trim();
            if (!trimmed.isEmpty()) {
                normalizedNames.putIfAbsent(trimmed.toLowerCase(Locale.ROOT), trimmed);
            }
        }

        if (normalizedNames.isEmpty()) {
            return new ArrayList<>();
        }

        List<Skill> existingSkills = skillRepository.findByLowerNames(normalizedNames.keySet());
        Map<String, Skill> skillsByLowerName = new HashMap<>();
        for (Skill existing : existingSkills) {
            skillsByLowerName.put(existing.getName().toLowerCase(Locale.ROOT), existing);
        }

        List<Skill> toCreate = new ArrayList<>();
        for (Map.Entry<String, String> entry : normalizedNames.entrySet()) {
            if (!skillsByLowerName.containsKey(entry.getKey())) {
                toCreate.add(new Skill(entry.getValue(), "General"));
            }
        }

        if (!toCreate.isEmpty()) {
            List<Skill> created = skillRepository.saveAll(toCreate);
            for (Skill skill : created) {
                skillsByLowerName.put(skill.getName().toLowerCase(Locale.ROOT), skill);
            }
        }

        List<Skill> resolved = new ArrayList<>(normalizedNames.size());
        for (String lowerName : normalizedNames.keySet()) {
            resolved.add(skillsByLowerName.get(lowerName));
        }
        return resolved;
    }
}
