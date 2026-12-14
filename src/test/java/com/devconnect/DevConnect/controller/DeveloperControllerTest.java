package com.devconnect.DevConnect.controller;

import com.devconnect.DevConnect.dto.developer.DeveloperResponse;
import com.devconnect.DevConnect.service.DeveloperService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(DeveloperController.class)
class DeveloperControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DeveloperService developerService;

    @Test
    void getAllDevelopersReturnsOkWithEmptyList() throws Exception {
        when(developerService.getAllDevelopers()).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/developers"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void searchDevelopersBySkillReturnsOkWithEmptyList() throws Exception {
        when(developerService.getDeveloperBySkill("Rust")).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/developers/search").param("skill", "Rust"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void createDeveloperValidatesPhoneNumber() throws Exception {
        String missingPhoneJson = """
                {
                  "name": "Ada Lovelace",
                  "email": "ada@example.com",
                  "bio": "Backend engineer",
                  "yearsOfExperience": 4
                }
                """;

        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(missingPhoneJson))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createDeveloperReturnsCreated() throws Exception {
        DeveloperResponse response = new DeveloperResponse();
        response.setId(1L);
        response.setName("Ada Lovelace");
        response.setEmail("ada@example.com");
        response.setPhoneNumber("9876543210");
        response.setSkills(List.of("Java"));

        when(developerService.createDeveloper(any())).thenReturn(response);

        String validJson = """
                {
                  "name": "Ada Lovelace",
                  "email": "ada@example.com",
                  "phoneNumber": "9876543210",
                  "bio": "Backend engineer",
                  "yearsOfExperience": 4,
                  "skills": ["Java"]
                }
                """;

        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.phoneNumber").value("9876543210"));
    }

    @Test
    void createDeveloperReturnsConflictOnDuplicate() throws Exception {
        when(developerService.createDeveloper(any())).thenReturn(null);

        String duplicateJson = """
                {
                  "name": "Ada Lovelace",
                  "email": "ada@example.com",
                  "phoneNumber": "9876543210",
                  "bio": "Backend engineer",
                  "yearsOfExperience": 4
                }
                """;

        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicateJson))
                .andExpect(status().isConflict());
    }

    @Test
    void getDeveloperByIdReturnsNotFoundWhenMissing() throws Exception {
        when(developerService.getDeveloperById(42L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/developers/42"))
                .andExpect(status().isNotFound());
    }

    @Test
    void replaceDeveloperReturnsOkAndNotFoundWhenMissing() throws Exception {
        DeveloperResponse response = new DeveloperResponse();
        response.setId(1L);
        response.setName("Ada Updated");
        response.setEmail("ada@example.com");
        response.setPhoneNumber("9876543210");

        when(developerService.replaceDeveloper(eq(1L), any())).thenReturn(response);
        when(developerService.replaceDeveloper(eq(99L), any())).thenReturn(null);

        String putJson = """
                {
                  "name": "Ada Updated",
                  "email": "ada@example.com",
                  "phoneNumber": "9876543210",
                  "bio": "Updated bio",
                  "yearsOfExperience": 5
                }
                """;

        mockMvc.perform(put("/api/v1/developers/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Ada Updated"));

        mockMvc.perform(put("/api/v1/developers/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putJson))
                .andExpect(status().isNotFound());
    }

    @Test
    void patchDeveloperReturnsOkWithExplicitNullAndNotFoundWhenMissing() throws Exception {
        DeveloperResponse response = new DeveloperResponse();
        response.setId(1L);
        response.setCity("Pune");

        when(developerService.updateDeveloper(eq(1L), any())).thenReturn(response);
        when(developerService.updateDeveloper(eq(42L), any())).thenReturn(null);

        mockMvc.perform(patch("/api/v1/developers/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"city\":\"Pune\",\"bio\":null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.city").value("Pune"));

        mockMvc.perform(patch("/api/v1/developers/42")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"city\":\"Pune\"}"))
                .andExpect(status().isNotFound());
    }
}
