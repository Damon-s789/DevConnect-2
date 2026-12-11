package com.devconnect.DevConnect.controller;

import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.exception.DuplicateResourceException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.service.DeveloperService;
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

@WebMvcTest(DeveloperController.class)
class DeveloperControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DeveloperService developerService;

    @Test
    void createDeveloper_validRequest_returns201() throws Exception {
        DeveloperResponseDTO response = new DeveloperResponseDTO();
        response.setId(1L);
        response.setName("Ada Lovelace");
        response.setEmail("ada@devconnect.io");
        response.setBio("Backend engineer");
        response.setYearsOfExperience(5.0);
        response.setSkills(List.of("Java"));

        when(developerService.createDeveloper(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Ada Lovelace",
                                  "email": "ada@devconnect.io",
                                  "phoneNumber": "+14155550101",
                                  "bio": "Backend engineer",
                                  "yearsOfExperience": 5.0,
                                  "skills": ["Java"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.yearsOfExperience").value(5.0))
                .andExpect(jsonPath("$.skills[0]").value("Java"));
    }

    @Test
    void createDeveloper_invalidPayload_returns400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "A",
                                  "email": "not-an-email",
                                  "phoneNumber": "123",
                                  "bio": "",
                                  "yearsOfExperience": -1
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.phoneNumber").exists());
    }

    @Test
    void createDeveloper_duplicate_returns409() throws Exception {
        when(developerService.createDeveloper(any()))
                .thenThrow(new DuplicateResourceException("Duplicate email or phone"));

        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Ada Lovelace",
                                  "email": "ada@devconnect.io",
                                  "phoneNumber": "+14155550101",
                                  "bio": "Backend engineer",
                                  "yearsOfExperience": 5.0
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void getDeveloperById_notFound_returns404() throws Exception {
        when(developerService.getDeveloperById(99L))
                .thenThrow(new ResourceNotFoundException("Developer not found with id: 99"));

        mockMvc.perform(get("/api/v1/developers/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void patchDeveloper_validRequest_returns200() throws Exception {
        DeveloperResponseDTO response = new DeveloperResponseDTO();
        response.setId(1L);
        response.setName("Ada Lovelace");
        response.setYearsOfExperience(6.0);

        when(developerService.updateDeveloper(eq(1L), any())).thenReturn(response);

        mockMvc.perform(patch("/api/v1/developers/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "yearsOfExperience": 6.0
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.yearsOfExperience").value(6.0));
    }

    @Test
    void patchDeveloper_multilineBio_returns200() throws Exception {
        DeveloperResponseDTO response = new DeveloperResponseDTO();
        response.setId(1L);
        response.setBio("Line 1\nLine 2");

        when(developerService.updateDeveloper(eq(1L), any())).thenReturn(response);

        mockMvc.perform(patch("/api/v1/developers/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "bio": "Line 1\\nLine 2"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bio").value("Line 1\nLine 2"));
    }

    @Test
    void patchDeveloper_blankBioWithNewlines_returns400() throws Exception {
        mockMvc.perform(patch("/api/v1/developers/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "bio": "   \\n  "
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.bio").exists());
    }
}
