package com.devconnect.DevConnect.service.impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.DeveloperResponse;
import com.devconnect.DevConnect.dto.developer.ReplaceDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequest;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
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
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeveloperServiceImplTest {

    @Mock
    private DeveloperRepository developerRepository;

    @Mock
    private SkillRepository skillRepository;

    private DeveloperServiceImpl developerService;

    @BeforeEach
    void setUp() {
        SkillResolver skillResolver = new SkillResolver(skillRepository);
        developerService = new DeveloperServiceImpl(developerRepository, skillResolver);
    }

    @Test
    void createDeveloperSavesAndMapsSkills() {
        CreateDeveloperRequest request = new CreateDeveloperRequest();
        request.setName("Ada Lovelace");
        request.setEmail("ada@example.com");
        request.setPhoneNumber("9876543210");
        request.setBio("Backend engineer");
        request.setCity("Bengaluru");
        request.setYearsOfExperience(4.5);
        request.setGithubUrl("https://github.com/ada");
        request.setLinkedInUrl("https://linkedin.com/in/ada");
        request.setSkills(List.of("Java", "java", "Spring Boot"));

        when(developerRepository.findByEmail("ada@example.com")).thenReturn(Optional.empty());
        when(developerRepository.findByPhoneNumber("9876543210")).thenReturn(Optional.empty());
        when(skillRepository.findByNameIgnoreCase("Java")).thenReturn(Optional.of(new Skill("Java")));
        when(skillRepository.findByNameIgnoreCase("Spring Boot")).thenReturn(Optional.empty());
        when(skillRepository.save(any(Skill.class))).thenAnswer(inv -> inv.getArgument(0));
        when(developerRepository.save(any(Developer.class))).thenAnswer(inv -> {
            Developer dev = inv.getArgument(0);
            dev.setId(1L);
            return dev;
        });

        DeveloperResponse response = developerService.createDeveloper(request);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getPhoneNumber()).isEqualTo("9876543210");
        assertThat(response.getSkills()).containsExactly("Java", "Spring Boot");
    }

    @Test
    void createDeveloperReturnsNullOnDuplicateEmail() {
        CreateDeveloperRequest request = new CreateDeveloperRequest();
        request.setEmail("ada@example.com");
        request.setPhoneNumber("9876543210");

        when(developerRepository.findByEmail("ada@example.com")).thenReturn(Optional.of(new Developer()));

        assertThat(developerService.createDeveloper(request)).isNull();
    }

    @Test
    void createDeveloperReturnsNullOnDuplicatePhoneNumber() {
        CreateDeveloperRequest request = new CreateDeveloperRequest();
        request.setEmail("ada@example.com");
        request.setPhoneNumber("9876543210");

        when(developerRepository.findByEmail("ada@example.com")).thenReturn(Optional.empty());
        when(developerRepository.findByPhoneNumber("9876543210")).thenReturn(Optional.of(new Developer()));

        assertThat(developerService.createDeveloper(request)).isNull();
    }

    @Test
    void replaceDeveloperReplacesAllFieldsAndClearsOmittedOptionalFields() {
        Developer existing = new Developer("Old Name", "old@example.com", "1111111111");
        existing.setId(10L);
        existing.setBio("Old bio");
        existing.setCity("Old City");
        existing.setGithubInURL("https://github.com/old");
        existing.setLinkedInURL("https://linkedin.com/in/old");
        existing.setSkills(List.of(new Skill("Java")));

        ReplaceDeveloperRequest request = new ReplaceDeveloperRequest();
        request.setName("New Name");
        request.setEmail("new@example.com");
        request.setPhoneNumber("2222222222");
        request.setBio("New bio");
        request.setYearsOfExperience(6.0);

        when(developerRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(developerRepository.findByEmail("new@example.com")).thenReturn(Optional.empty());
        when(developerRepository.findByPhoneNumber("2222222222")).thenReturn(Optional.empty());
        when(developerRepository.save(any(Developer.class))).thenAnswer(inv -> inv.getArgument(0));

        DeveloperResponse response = developerService.replaceDeveloper(10L, request);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(10L);
        assertThat(response.getName()).isEqualTo("New Name");
        assertThat(response.getEmail()).isEqualTo("new@example.com");
        assertThat(response.getPhoneNumber()).isEqualTo("2222222222");
        assertThat(response.getCity()).isNull();
        assertThat(response.getGithubUrl()).isNull();
        assertThat(response.getLinkedInUrl()).isNull();
        assertThat(response.getSkills()).isEmpty();
    }

    @Test
    void replaceDeveloperThrowsConflictOnDuplicatePhoneNumber() {
        Developer existing = new Developer("Ada", "ada@example.com", "1111111111");
        existing.setId(10L);
        Developer other = new Developer("Bob", "bob@example.com", "2222222222");
        other.setId(11L);

        ReplaceDeveloperRequest request = new ReplaceDeveloperRequest();
        request.setName("Ada");
        request.setEmail("ada@example.com");
        request.setPhoneNumber("2222222222");
        request.setBio("Bio");
        request.setYearsOfExperience(3.0);

        when(developerRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(developerRepository.findByEmail("ada@example.com")).thenReturn(Optional.of(existing));
        when(developerRepository.findByPhoneNumber("2222222222")).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> developerService.replaceDeveloper(10L, request))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void updateDeveloperPatchesOnlyProvidedFieldsAndPreservesOmittedAndNullFields() {
        Developer existing = new Developer("Ada", "ada@example.com", "9876543210");
        existing.setId(5L);
        existing.setBio("Original bio");
        existing.setCity("Delhi");
        existing.setGithubInURL("https://github.com/ada");
        existing.setYearsOfExperience(3.0);
        existing.setSkills(List.of(new Skill("Java")));

        UpdateDeveloperRequest request = new UpdateDeveloperRequest();
        request.setCity("Mumbai");
        request.setGithubUrl(null);
        request.setSkills(null);

        when(developerRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(developerRepository.save(any(Developer.class))).thenAnswer(inv -> inv.getArgument(0));

        DeveloperResponse response = developerService.updateDeveloper(5L, request);

        assertThat(response.getId()).isEqualTo(5L);
        assertThat(response.getName()).isEqualTo("Ada");
        assertThat(response.getBio()).isEqualTo("Original bio");
        assertThat(response.getCity()).isEqualTo("Mumbai");
        assertThat(response.getGithubUrl()).isEqualTo("https://github.com/ada");
        assertThat(response.getSkills()).containsExactly("Java");
    }

    @Test
    void updateDeveloperWithEmptySkillsClearsSkills() {
        Developer existing = new Developer("Ada", "ada@example.com", "9876543210");
        existing.setId(5L);
        existing.setBio("Original bio");
        existing.setSkills(List.of(new Skill("Java")));

        UpdateDeveloperRequest request = new UpdateDeveloperRequest();
        request.setSkills(List.of());

        when(developerRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(developerRepository.save(any(Developer.class))).thenAnswer(inv -> inv.getArgument(0));

        DeveloperResponse response = developerService.updateDeveloper(5L, request);

        assertThat(response.getSkills()).isEmpty();
    }

    @Test
    void updateDeveloperThrowsConflictWhenEmailOrPhoneBelongsToAnotherDeveloper() {
        Developer existing = new Developer("Ada", "ada@example.com", "9876543210");
        existing.setId(5L);
        Developer other = new Developer("Bob", "bob@example.com", "9999999999");
        other.setId(6L);

        UpdateDeveloperRequest emailRequest = new UpdateDeveloperRequest();
        emailRequest.setEmail("bob@example.com");

        when(developerRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(developerRepository.findByEmail("bob@example.com")).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> developerService.updateDeveloper(5L, emailRequest))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);

        UpdateDeveloperRequest phoneRequest = new UpdateDeveloperRequest();
        phoneRequest.setPhoneNumber("9999999999");

        when(developerRepository.findByPhoneNumber("9999999999")).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> developerService.updateDeveloper(5L, phoneRequest))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void getDeveloperBySkillTrimsInputAndReturnsEmptyForBlank() {
        Developer dev = new Developer("Ada", "ada@example.com", "9876543210");
        dev.setId(1L);
        dev.setBio("Bio");
        dev.setSkills(List.of(new Skill("Java")));

        when(developerRepository.getDeveloperBySkill("Java")).thenReturn(List.of(dev));

        assertThat(developerService.getDeveloperBySkill("  Java  "))
                .hasSize(1)
                .extracting(DeveloperResponse::getId)
                .containsExactly(1L);
        verify(developerRepository).getDeveloperBySkill("Java");

        assertThat(developerService.getDeveloperBySkill("   ")).isEmpty();
        assertThat(developerService.getDeveloperBySkill(null)).isEmpty();
        verifyNoInteractions(skillRepository);
    }
}
