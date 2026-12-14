package com.devconnect.DevConnect.service.impl;

import com.devconnect.DevConnect.dto.project.CreateProjectRequest;
import com.devconnect.DevConnect.dto.project.ProjectResponse;
import com.devconnect.DevConnect.dto.project.ReplaceProjectRequest;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequest;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectMemberRole;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
    void setUp() {
        SkillResolver skillResolver = new SkillResolver(skillRepository);
        projectService = new ProjectServiceImpl(projectRepository, developerRepository, skillResolver);
    }

    @Test
    void createProjectSavesWithOwnerAndTechStack() {
        Developer owner = new Developer("Ada", "ada@example.com", "9876543210");
        owner.setId(1L);

        CreateProjectRequest request = new CreateProjectRequest();
        request.setProjectTitle("DevConnect");
        request.setProjectDescription("Collaboration platform");
        request.setOwnerId(1L);
        request.setTechStack(List.of("Spring Boot", "PostgreSQL"));
        request.setGitHubUrl("https://github.com/org/devconnect");

        when(developerRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(projectRepository.findByProjectTitleIgnoreCaseAndProjectOwnerId("DevConnect", 1L))
                .thenReturn(Optional.empty());
        when(skillRepository.findByNameIgnoreCase("Spring Boot")).thenReturn(Optional.of(new Skill("Spring Boot")));
        when(skillRepository.findByNameIgnoreCase("PostgreSQL")).thenReturn(Optional.of(new Skill("PostgreSQL")));
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> {
            Project project = inv.getArgument(0);
            project.setProjectId(100L);
            return project;
        });

        ProjectResponse response = projectService.createProject(request);

        assertThat(response).isNotNull();
        assertThat(response.getProjectId()).isEqualTo(100L);
        assertThat(response.getOwnerId()).isEqualTo(1L);
        assertThat(response.getOwnerName()).isEqualTo("Ada");
        assertThat(response.getTechStack()).containsExactly("Spring Boot", "PostgreSQL");
    }

    @Test
    void createProjectReturnsNullWhenDuplicateTitleForSameOwner() {
        Developer owner = new Developer("Ada", "ada@example.com", "9876543210");
        owner.setId(1L);

        CreateProjectRequest request = new CreateProjectRequest();
        request.setProjectTitle("DevConnect");
        request.setProjectDescription("Collaboration platform");
        request.setOwnerId(1L);

        when(developerRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(projectRepository.findByProjectTitleIgnoreCaseAndProjectOwnerId("DevConnect", 1L))
                .thenReturn(Optional.of(new Project()));

        assertThat(projectService.createProject(request)).isNull();
    }

    @Test
    void createProjectThrowsNotFoundWhenOwnerMissing() {
        CreateProjectRequest request = new CreateProjectRequest();
        request.setProjectTitle("DevConnect");
        request.setProjectDescription("Collaboration platform");
        request.setOwnerId(99L);

        when(developerRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectService.createProject(request))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void replaceProjectReplacesAllFieldsAndClearsOmittedOptionalFields() {
        Developer owner = new Developer("Ada", "ada@example.com", "9876543210");
        owner.setId(1L);
        LocalDateTime createdAt = LocalDateTime.of(2026, 1, 1, 10, 0);

        Project existing = new Project();
        existing.setProjectId(10L);
        existing.setProjectTitle("Old");
        existing.setProjectDescription("Old desc");
        existing.setProjectOwner(owner);
        existing.setGitHubUrl("https://github.com/old");
        existing.setTechStack(List.of(new Skill("Python")));
        existing.setProjectCreatedAt(createdAt);

        ReplaceProjectRequest request = new ReplaceProjectRequest();
        request.setProjectTitle("New");
        request.setProjectDescription("New desc");
        request.setOwnerId(1L);

        when(projectRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(developerRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(projectRepository.findByProjectTitleIgnoreCaseAndProjectOwnerId("New", 1L))
                .thenReturn(Optional.empty());
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        ProjectResponse response = projectService.replaceProject(10L, request);

        assertThat(response.getProjectId()).isEqualTo(10L);
        assertThat(response.getProjectCreatedAt()).isEqualTo(createdAt);
        assertThat(response.getProjectTitle()).isEqualTo("New");
        assertThat(response.getProjectDescription()).isEqualTo("New desc");
        assertThat(response.getGitHubUrl()).isNull();
        assertThat(response.getTechStack()).isEmpty();
    }

    @Test
    void updateProjectPatchesOnlySuppliedFieldsAndPreservesOmittedAndNullFields() {
        Developer owner = new Developer("Ada", "ada@example.com", "9876543210");
        owner.setId(1L);
        Project existing = new Project();
        existing.setProjectId(10L);
        existing.setProjectTitle("DevConnect");
        existing.setProjectDescription("Old desc");
        existing.setProjectOwner(owner);
        existing.setGitHubUrl("https://github.com/org/devconnect");
        existing.setTechStack(List.of(new Skill("Java")));

        UpdateProjectRequest request = new UpdateProjectRequest();
        request.setProjectDescription("Updated desc");
        request.setGitHubUrl(null);
        request.setTechStack(null);

        when(projectRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        ProjectResponse response = projectService.updateProject(10L, request);

        assertThat(response.getProjectId()).isEqualTo(10L);
        assertThat(response.getProjectTitle()).isEqualTo("DevConnect");
        assertThat(response.getProjectDescription()).isEqualTo("Updated desc");
        assertThat(response.getGitHubUrl()).isEqualTo("https://github.com/org/devconnect");
        assertThat(response.getTechStack()).containsExactly("Java");
    }

    @Test
    void updateProjectWithEmptyTechStackClearsTechStack() {
        Developer owner = new Developer("Ada", "ada@example.com", "9876543210");
        owner.setId(1L);
        Project existing = new Project();
        existing.setProjectId(10L);
        existing.setProjectTitle("DevConnect");
        existing.setProjectDescription("Desc");
        existing.setProjectOwner(owner);
        existing.setTechStack(List.of(new Skill("Java")));

        UpdateProjectRequest request = new UpdateProjectRequest();
        request.setTechStack(List.of());

        when(projectRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        ProjectResponse response = projectService.updateProject(10L, request);

        assertThat(response.getTechStack()).isEmpty();
    }

    @Test
    void getProjectByDeveloperIdMapsOwnedAndJoinedProjectsWithMembers() {
        Developer owner = new Developer("Ada", "ada@example.com", "9876543210");
        owner.setId(1L);
        Developer memberDev = new Developer("Bob", "bob@example.com", "8888888888");
        memberDev.setId(2L);

        Project project = new Project();
        project.setProjectId(50L);
        project.setProjectTitle("DevConnect");
        project.setProjectDescription("Platform");
        project.setProjectOwner(owner);

        ProjectMember member = new ProjectMember();
        member.setId(7L);
        member.setDeveloper(memberDev);
        member.setProject(project);
        member.setRole(ProjectMemberRole.MEMBER);
        project.setMembers(List.of(member));

        when(projectRepository.findByDeveloperId(2L)).thenReturn(List.of(project));

        List<ProjectResponse> results = projectService.getProjectByDeveloperId(2L);

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getOwnerId()).isEqualTo(1L);
        assertThat(results.get(0).getMembers()).hasSize(1);
        assertThat(results.get(0).getMembers().get(0).getDeveloperId()).isEqualTo(2L);
        assertThat(results.get(0).getMembers().get(0).getDeveloperName()).isEqualTo("Bob");
        assertThat(results.get(0).getMembers().get(0).getRole()).isEqualTo(ProjectMemberRole.MEMBER);
    }

    @Test
    void getProjectBySkillTrimsInputAndReturnsEmptyForBlank() {
        Developer owner = new Developer("Ada", "ada@example.com", "9876543210");
        owner.setId(1L);
        Project project = new Project();
        project.setProjectId(10L);
        project.setProjectTitle("DevConnect");
        project.setProjectDescription("Desc");
        project.setProjectOwner(owner);
        project.setTechStack(List.of(new Skill("Spring Boot")));

        when(projectRepository.findBySkill("Spring Boot")).thenReturn(List.of(project));

        assertThat(projectService.getProjectBySkill("  Spring Boot  ")).hasSize(1);
        verify(projectRepository).findBySkill("Spring Boot");

        assertThat(projectService.getProjectBySkill("   ")).isEmpty();
        assertThat(projectService.getProjectBySkill(null)).isEmpty();
    }
}
