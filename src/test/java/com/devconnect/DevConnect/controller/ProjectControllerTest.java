package com.devconnect.DevConnect.controller;

import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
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
    void createProject_validRequest_returns201() throws Exception {
        ProjectResponseDTO response = new ProjectResponseDTO();
        response.setId(1L);
        response.setProjectTitle("DevConnect Core");
        response.setOwnerId(1L);
        response.setOwnerName("Ada Lovelace");
        response.setTechStack(List.of("Java", "Spring Boot"));

        when(projectService.createProject(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "projectTitle": "DevConnect Core",
                                  "description": "Developer collaboration platform",
                                  "ownerId": 1,
                                  "techStack": ["Java", "Spring Boot"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.projectTitle").value("DevConnect Core"))
                .andExpect(jsonPath("$.ownerId").value(1L));
    }

    @Test
    void createProject_missingOwnerId_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "projectTitle": "DevConnect Core",
                                  "description": "Developer collaboration platform"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.ownerId").exists());
    }

    @Test
    void getProjectById_notFound_returns404() throws Exception {
        when(projectService.getProjectById(404L))
                .thenThrow(new ResourceNotFoundException("Project not found with id: 404"));

        mockMvc.perform(get("/api/v1/projects/404"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void patchProject_validRequest_returns200() throws Exception {
        ProjectResponseDTO response = new ProjectResponseDTO();
        response.setId(1L);
        response.setDescription("Patched");

        when(projectService.updateProject(eq(1L), any())).thenReturn(response);

        mockMvc.perform(patch("/api/v1/projects/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "description": "Patched"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Patched"));
    }

    @Test
    void patchProject_multilineDescription_returns200() throws Exception {
        ProjectResponseDTO response = new ProjectResponseDTO();
        response.setId(1L);
        response.setDescription("Line 1\nLine 2");

        when(projectService.updateProject(eq(1L), any())).thenReturn(response);

        mockMvc.perform(patch("/api/v1/projects/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "description": "Line 1\\nLine 2"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Line 1\nLine 2"));
    }

    @Test
    void patchProject_blankDescriptionWithNewlines_returns400() throws Exception {
        mockMvc.perform(patch("/api/v1/projects/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "description": "  \\n  "
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.description").exists());
    }

    @Test
    void createProject_validMembersArray_returns201() throws Exception {
        ProjectResponseDTO response = new ProjectResponseDTO();
        response.setId(1L);
        response.setProjectTitle("DevConnect Core");
        response.setOwnerId(1L);

        when(projectService.createProject(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "projectTitle": "DevConnect Core",
                                  "description": "Developer collaboration platform",
                                  "ownerId": 1,
                                  "members": [
                                    { "developerId": 2, "role": "CONTRIBUTOR" }
                                  ]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L));
    }

    @Test
    void createProject_nullMemberElement_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "projectTitle": "DevConnect Core",
                                  "description": "Developer collaboration platform",
                                  "ownerId": 1,
                                  "members": [null]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void replaceProject_nullMemberElement_returns400() throws Exception {
        mockMvc.perform(put("/api/v1/projects/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "projectTitle": "DevConnect Core",
                                  "description": "Developer collaboration platform",
                                  "ownerId": 1,
                                  "members": [null]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void patchProject_nullMemberElement_returns400() throws Exception {
        mockMvc.perform(patch("/api/v1/projects/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "members": [null]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
}
