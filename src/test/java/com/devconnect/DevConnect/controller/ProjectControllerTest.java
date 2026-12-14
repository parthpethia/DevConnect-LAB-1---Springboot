package com.devconnect.DevConnect.controller;

import com.devconnect.DevConnect.dto.project.ProjectResponse;
import com.devconnect.DevConnect.service.ProjectService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProjectController.class)
class ProjectControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProjectService projectService;

    @Test
    void getAllProjectsReturnsOkWithEmptyList() throws Exception {
        when(projectService.getAllProjects()).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/projects"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void getProjectByIdReturnsNotFoundWhenMissing() throws Exception {
        when(projectService.getProjectById(99L)).thenReturn(null);

        mockMvc.perform(get("/api/v1/projects/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void searchProjectsBySkillReturnsMatchingOrEmptyOk() throws Exception {
        ProjectResponse response = new ProjectResponse();
        response.setProjectId(10L);
        response.setProjectTitle("DevConnect");
        response.setTechStack(List.of("Java"));

        when(projectService.getProjectBySkill("Java")).thenReturn(List.of(response));
        when(projectService.getProjectBySkill("Rust")).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/projects/search").param("skill", "Java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].projectTitle").value("DevConnect"));

        mockMvc.perform(get("/api/v1/projects/search").param("skill", "Rust"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void getProjectsByDeveloperIdReturnsMatchingOrEmptyOk() throws Exception {
        ProjectResponse response = new ProjectResponse();
        response.setProjectId(10L);
        response.setProjectTitle("DevConnect");
        response.setOwnerId(1L);

        when(projectService.getProjectByDeveloperId(1L)).thenReturn(List.of(response));
        when(projectService.getProjectByDeveloperId(99L)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/projects/developer/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].projectId").value(10L));

        mockMvc.perform(get("/api/v1/projects/developer/99"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void createProjectReturnsCreatedAndConflict() throws Exception {
        ProjectResponse response = new ProjectResponse();
        response.setProjectId(10L);
        response.setProjectTitle("DevConnect");
        response.setOwnerId(1L);
        response.setTechStack(List.of("Java", "Spring Boot"));

        when(projectService.createProject(any())).thenReturn(response);

        String validJson = """
                {
                  "projectTitle": "DevConnect",
                  "projectDescription": "Developer network",
                  "ownerId": 1,
                  "techStack": ["Java", "Spring Boot"]
                }
                """;

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.projectId").value(10L))
                .andExpect(jsonPath("$.ownerId").value(1L));

        when(projectService.createProject(any())).thenReturn(null);

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validJson))
                .andExpect(status().isConflict());
    }

    @Test
    void replaceProjectReturnsOkAndNotFoundWhenMissing() throws Exception {
        ProjectResponse response = new ProjectResponse();
        response.setProjectId(10L);
        response.setProjectTitle("Updated");

        when(projectService.replaceProject(eq(10L), any())).thenReturn(response);
        when(projectService.replaceProject(eq(99L), any())).thenReturn(null);

        String putJson = """
                {
                  "projectTitle": "Updated",
                  "projectDescription": "Updated desc",
                  "ownerId": 1
                }
                """;

        mockMvc.perform(put("/api/v1/projects/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectTitle").value("Updated"));

        mockMvc.perform(put("/api/v1/projects/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putJson))
                .andExpect(status().isNotFound());
    }

    @Test
    void patchProjectReturnsOkAndNotFoundWhenMissing() throws Exception {
        ProjectResponse response = new ProjectResponse();
        response.setProjectId(10L);
        response.setProjectDescription("Patched desc");

        when(projectService.updateProject(eq(10L), any())).thenReturn(response);
        when(projectService.updateProject(eq(99L), any())).thenReturn(null);

        mockMvc.perform(patch("/api/v1/projects/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectDescription\":\"Patched desc\",\"gitHubUrl\":null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectDescription").value("Patched desc"));

        mockMvc.perform(patch("/api/v1/projects/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectDescription\":\"Patched desc\"}"))
                .andExpect(status().isNotFound());
    }
}
