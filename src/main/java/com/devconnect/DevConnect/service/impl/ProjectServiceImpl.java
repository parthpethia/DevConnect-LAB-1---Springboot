package com.devconnect.DevConnect.service.impl;

import com.devconnect.DevConnect.dto.project.CreateProjectRequest;
import com.devconnect.DevConnect.dto.project.ProjectResponse;
import com.devconnect.DevConnect.dto.project.ReplaceProjectRequest;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequest;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;
    private final SkillResolver skillResolver;

    public ProjectServiceImpl(
            ProjectRepository projectRepository,
            DeveloperRepository developerRepository,
            SkillResolver skillResolver
    ) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
        this.skillResolver = skillResolver;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponse> getAllProjects() {
        return projectRepository.findAll().stream()
                .map(ProjectResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProjectResponse getProjectById(Long projectId) {
        return projectRepository.findById(projectId)
                .map(ProjectResponse::from)
                .orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponse> getProjectBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            return List.of();
        }
        return projectRepository.findBySkill(skill.trim()).stream()
                .map(ProjectResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponse> getProjectByDeveloperId(Long developerId) {
        return projectRepository.findByDeveloperId(developerId).stream()
                .map(ProjectResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public ProjectResponse createProject(CreateProjectRequest request) {
        Developer owner = findOwnerOrThrow(request.getOwnerId());
        if (projectRepository.findByProjectTitleIgnoreCaseAndProjectOwnerId(
                request.getProjectTitle(), owner.getId()).isPresent()) {
            return null;
        }

        Project project = new Project();
        applyProjectDetails(
                project,
                request.getProjectTitle(),
                request.getProjectDescription(),
                owner,
                request.getGitHubUrl(),
                request.getTechStack()
        );

        return ProjectResponse.from(projectRepository.save(project));
    }

    @Override
    @Transactional
    public ProjectResponse replaceProject(Long projectId, ReplaceProjectRequest request) {
        Optional<Project> existing = projectRepository.findById(projectId);
        if (existing.isEmpty()) {
            return null;
        }

        Project project = existing.get();
        Developer owner = findOwnerOrThrow(request.getOwnerId());
        ensureUniqueTitleForOwner(projectId, request.getProjectTitle(), owner.getId());

        applyProjectDetails(
                project,
                request.getProjectTitle(),
                request.getProjectDescription(),
                owner,
                request.getGitHubUrl(),
                request.getTechStack()
        );

        return ProjectResponse.from(projectRepository.save(project));
    }

    @Override
    @Transactional
    public ProjectResponse updateProject(Long projectId, UpdateProjectRequest request) {
        Optional<Project> existing = projectRepository.findById(projectId);
        if (existing.isEmpty()) {
            return null;
        }

        Project project = existing.get();
        Developer targetOwner = project.getProjectOwner();

        if (request.getOwnerId() != null) {
            targetOwner = findOwnerOrThrow(request.getOwnerId());
        }

        String targetTitle = project.getProjectTitle();
        if (request.getProjectTitle() != null) {
            if (request.getProjectTitle().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Project title must not be blank");
            }
            targetTitle = request.getProjectTitle();
        }

        if (request.getProjectTitle() != null || request.getOwnerId() != null) {
            ensureUniqueTitleForOwner(projectId, targetTitle, targetOwner.getId());
        }

        project.setProjectOwner(targetOwner);
        project.setProjectTitle(targetTitle);

        if (request.getProjectDescription() != null) {
            if (request.getProjectDescription().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Project description must not be blank");
            }
            project.setProjectDescription(request.getProjectDescription());
        }
        if (request.getGitHubUrl() != null) {
            project.setGitHubUrl(request.getGitHubUrl());
        }
        if (request.getTechStack() != null) {
            project.setTechStack(skillResolver.resolveSkills(request.getTechStack()));
        }

        return ProjectResponse.from(projectRepository.save(project));
    }

    private Developer findOwnerOrThrow(Long ownerId) {
        return developerRepository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner developer not found"));
    }

    private void ensureUniqueTitleForOwner(Long projectId, String title, Long ownerId) {
        projectRepository.findByProjectTitleIgnoreCaseAndProjectOwnerId(title, ownerId)
                .filter(other -> !other.getProjectId().equals(projectId))
                .ifPresent(other -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Project title already exists for owner");
                });
    }

    private void applyProjectDetails(
            Project project,
            String title,
            String description,
            Developer owner,
            String gitHubUrl,
            List<String> techStack
    ) {
        project.setProjectTitle(title);
        project.setProjectDescription(description);
        project.setProjectOwner(owner);
        project.setGitHubUrl(gitHubUrl);
        project.setTechStack(skillResolver.resolveSkills(techStack));
    }
}
