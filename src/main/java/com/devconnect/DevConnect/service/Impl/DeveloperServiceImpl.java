package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class DeveloperServiceImpl implements DeveloperService {

    // ─── In-Memory Storage ────────────────────────────────────────
    // ConcurrentHashMap is thread-safe — safe for concurrent requests
    // AtomicLong is thread-safe for ID generation
    // WARNING: All data is lost when the server restarts!
    private final Map<Long, Developer> developerStore = new ConcurrentHashMap<>();
    private final AtomicLong counter = new AtomicLong(1);

    @Override
    public List<Developer> getAllDevelopers() {
        return new ArrayList<>(developerStore.values());
    }

    @Override
    public Developer getDeveloperById(Long developerId) {
        if (developerId == null) {
            return null;
        }
        return developerStore.get(developerId);
    }

    @Override
    public List<Developer> getDevelopersBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            return List.of();
        }
        List<Developer> developersWithSkill = new ArrayList<>();
        for (Developer developer : developerStore.values()) {
            if (hasSkill(developer, skill)) {
                developersWithSkill.add(developer);
            }
        }
        return developersWithSkill;
    }

    @Override
    public List<Developer> searchDevelopers(String skill, String name, int count) {
        if (count <= 0) {
            return List.of();
        }
        boolean hasSkillFilter = skill != null && !skill.isBlank();
        boolean hasNameFilter = name != null && !name.isBlank();
        String normalizedName = hasNameFilter ? name.toLowerCase(Locale.ROOT) : null;

        List<Developer> results = new ArrayList<>();
        for (Developer developer : developerStore.values()) {
            if (hasSkillFilter && !hasSkill(developer, skill)) {
                continue;
            }
            if (hasNameFilter) {
                String devName = developer.getName();
                if (devName == null || !devName.toLowerCase(Locale.ROOT).contains(normalizedName)) {
                    continue;
                }
            }
            results.add(developer);
            if (results.size() >= count) {
                break;
            }
        }
        return results;
    }

    @Override
    public synchronized Developer createDeveloper(Developer newDeveloper) {
        if (newDeveloper == null) {
            return null;
        }

        if (getDeveloperByEmail(newDeveloper.getEmail()) != null ||
                getDeveloperByPhone(newDeveloper.getPhoneNumber()) != null) {
            return null;
        }

        newDeveloper.setId(counter.getAndIncrement());
        if (newDeveloper.getSkills() == null) {
            newDeveloper.setSkills(new ArrayList<>());
        }
        if (newDeveloper.getCreatedAt() == null) {
            newDeveloper.setCreatedAt(LocalDateTime.now());
        }
        developerStore.put(newDeveloper.getId(), newDeveloper);

        return newDeveloper;
    }

    @Override
    public Developer getDeveloperByEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        for (Developer developer : developerStore.values()) {
            if (email.equalsIgnoreCase(developer.getEmail())) {
                return developer;
            }
        }
        return null;
    }

    @Override
    public Developer getDeveloperByPhone(String phoneNo) {
        if (phoneNo == null || phoneNo.isBlank()) {
            return null;
        }
        for (Developer developer : developerStore.values()) {
            if (phoneNo.equals(developer.getPhoneNumber())) {
                return developer;
            }
        }
        return null;
    }

    private boolean hasSkill(Developer developer, String skill) {
        List<String> skills = developer.getSkills();
        if (skills == null) {
            return false;
        }
        for (String existingSkill : skills) {
            if (existingSkill != null && existingSkill.equalsIgnoreCase(skill)) {
                return true;
            }
        }
        return false;
    }

}
