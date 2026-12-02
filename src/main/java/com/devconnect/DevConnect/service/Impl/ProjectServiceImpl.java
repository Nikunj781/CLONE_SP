package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final Map<Long, Project> projectStore = new ConcurrentHashMap<>();
    private final AtomicLong counter = new AtomicLong(1);

    @Override
    public List<Project> getAllProjects() {
        return new ArrayList<>(projectStore.values());
    }

    @Override
    public Project getProjectById(Long id) {
        if (id == null) {
            return null;
        }
        return projectStore.get(id);
    }

    @Override
    public List<Project> getProjectsBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            return List.of();
        }
        List<Project> matchingProjects = new ArrayList<>();
        for (Project project : projectStore.values()) {
            if (hasSkill(project, skill)) {
                matchingProjects.add(project);
            }
        }
        return matchingProjects;
    }

    @Override
    public List<Project> getProjectsByDeveloperId(Long id) {
        if (id == null) {
            return List.of();
        }
        List<Project> matchingProjects = new ArrayList<>();
        for (Project project : projectStore.values()) {
            boolean isOwner = id.equals(project.getOwnerId());
            boolean isMember = project.getMembers() != null && project.getMembers().contains(id);
            if (isOwner || isMember) {
                matchingProjects.add(project);
            }
        }
        return matchingProjects;
    }

    @Override
    public synchronized Project createProject(Project project) {
        if (project == null) {
            return null;
        }
        if (isDuplicateProject(project)) {
            return null;
        }

        project.setProjectId(counter.getAndIncrement());
        if (project.getCreatedAt() == null) {
            project.setCreatedAt(LocalDateTime.now());
        }
        if (project.getSkills() == null) {
            project.setSkills(new ArrayList<>());
        }
        if (project.getMembers() == null) {
            project.setMembers(new ArrayList<>());
        }
        projectStore.put(project.getProjectId(), project);
        return project;
    }

    @Override
    public synchronized Project replaceProject(Long id, Project project) {
        if (id == null || project == null) {
            return null;
        }
        Project existing = projectStore.get(id);
        if (existing == null) {
            return null;
        }

        existing.setProjectTitle(project.getProjectTitle());
        existing.setDescription(project.getDescription());
        existing.setSkills(project.getSkills());
        existing.setOwnerId(project.getOwnerId());
        existing.setGithubUrl(project.getGithubUrl());
        existing.setMembers(project.getMembers());
        if (existing.getCreatedAt() == null) {
            existing.setCreatedAt(LocalDateTime.now());
        }
        return existing;
    }

    @Override
    public synchronized Project updateProject(Long id, Map<String, Object> updatedValues) {
        if (id == null || updatedValues == null) {
            return null;
        }
        Project existing = projectStore.get(id);
        if (existing == null) {
            return null;
        }

        if (updatedValues.containsKey("projectTitle")) {
            Object value = updatedValues.get("projectTitle");
            if (value == null || value instanceof String) {
                existing.setProjectTitle((String) value);
            }
        }
        if (updatedValues.containsKey("description")) {
            Object value = updatedValues.get("description");
            if (value == null || value instanceof String) {
                existing.setDescription((String) value);
            }
        }
        if (updatedValues.containsKey("githubUrl")) {
            Object value = updatedValues.get("githubUrl");
            if (value == null || value instanceof String) {
                existing.setGithubUrl((String) value);
            }
        }
        if (updatedValues.containsKey("ownerId")) {
            Long ownerId = parseLong(updatedValues.get("ownerId"));
            if (ownerId != null || updatedValues.get("ownerId") == null) {
                existing.setOwnerId(ownerId);
            }
        }
        if (updatedValues.containsKey("skills")) {
            Object value = updatedValues.get("skills");
            if (value == null) {
                existing.setSkills(new ArrayList<>());
            } else if (value instanceof List<?> rawList) {
                List<String> skills = new ArrayList<>();
                for (Object item : rawList) {
                    if (item != null) {
                        skills.add(item.toString());
                    }
                }
                existing.setSkills(skills);
            }
        }
        if (updatedValues.containsKey("members")) {
            Object value = updatedValues.get("members");
            if (value == null) {
                existing.setMembers(new ArrayList<>());
            } else if (value instanceof List<?> rawList) {
                List<Long> members = new ArrayList<>();
                for (Object item : rawList) {
                    Long memberId = parseLong(item);
                    if (memberId != null) {
                        members.add(memberId);
                    }
                }
                existing.setMembers(members);
            }
        }

        return existing;
    }

    private boolean isDuplicateProject(Project candidate) {
        String title = candidate.getProjectTitle();
        String githubUrl = candidate.getGithubUrl();

        for (Project existing : projectStore.values()) {
            if (githubUrl != null && !githubUrl.isBlank()
                    && githubUrl.equalsIgnoreCase(existing.getGithubUrl())) {
                return true;
            }
            if (title != null && !title.isBlank()
                    && title.equalsIgnoreCase(existing.getProjectTitle())
                    && Objects.equals(candidate.getOwnerId(), existing.getOwnerId())) {
                return true;
            }
        }
        return false;
    }

    private boolean hasSkill(Project project, String skill) {
        List<String> skills = project.getSkills();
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

    private Long parseLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value instanceof String str && !str.isBlank()) {
            try {
                return Long.parseLong(str.trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }
}
