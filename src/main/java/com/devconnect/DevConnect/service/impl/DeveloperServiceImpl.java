package com.devconnect.DevConnect.service.impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.DeveloperResponse;
import com.devconnect.DevConnect.dto.developer.ReplaceDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequest;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Service
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;
    private final SkillResolver skillResolver;

    public DeveloperServiceImpl(DeveloperRepository developerRepository, SkillResolver skillResolver) {
        this.developerRepository = developerRepository;
        this.skillResolver = skillResolver;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponse> getAllDevelopers() {
        return developerRepository.findAll().stream()
                .map(DeveloperResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DeveloperResponse> getDeveloperById(Long id) {
        return developerRepository.findById(id)
                .map(DeveloperResponse::from);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponse> getDeveloperBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            return List.of();
        }
        return developerRepository.getDeveloperBySkill(skill.trim()).stream()
                .map(DeveloperResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public DeveloperResponse createDeveloper(CreateDeveloperRequest request) {
        if (developerRepository.findByEmail(request.getEmail()).isPresent()
                || developerRepository.findByPhoneNumber(request.getPhoneNumber()).isPresent()) {
            return null;
        }

        Developer developer = new Developer();
        applyProfile(
                developer,
                request.getName(),
                request.getEmail(),
                request.getPhoneNumber(),
                request.getBio(),
                request.getCity(),
                request.getYearsOfExperience(),
                request.getGithubUrl(),
                request.getLinkedInUrl(),
                request.getSkills()
        );

        return DeveloperResponse.from(developerRepository.save(developer));
    }

    @Override
    @Transactional
    public DeveloperResponse replaceDeveloper(Long id, ReplaceDeveloperRequest request) {
        Optional<Developer> existing = developerRepository.findById(id);
        if (existing.isEmpty()) {
            return null;
        }

        Developer developer = existing.get();
        ensureUniqueEmail(id, request.getEmail());
        ensureUniquePhoneNumber(id, request.getPhoneNumber());

        applyProfile(
                developer,
                request.getName(),
                request.getEmail(),
                request.getPhoneNumber(),
                request.getBio(),
                request.getCity(),
                request.getYearsOfExperience(),
                request.getGithubUrl(),
                request.getLinkedInUrl(),
                request.getSkills()
        );

        return DeveloperResponse.from(developerRepository.save(developer));
    }

    @Override
    @Transactional
    public DeveloperResponse updateDeveloper(Long id, UpdateDeveloperRequest request) {
        Optional<Developer> existing = developerRepository.findById(id);
        if (existing.isEmpty()) {
            return null;
        }

        Developer developer = existing.get();

        if (request.getName() != null) {
            if (request.getName().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Name must not be blank");
            }
            developer.setName(request.getName());
        }
        if (request.getEmail() != null) {
            if (request.getEmail().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email must not be blank");
            }
            ensureUniqueEmail(id, request.getEmail());
            developer.setEmail(request.getEmail());
        }
        if (request.getPhoneNumber() != null) {
            if (request.getPhoneNumber().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Phone number must not be blank");
            }
            ensureUniquePhoneNumber(id, request.getPhoneNumber());
            developer.setPhoneNumber(request.getPhoneNumber());
        }
        if (request.getBio() != null) {
            if (request.getBio().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Bio must not be blank");
            }
            developer.setBio(request.getBio());
        }
        if (request.getCity() != null) {
            developer.setCity(request.getCity());
        }
        if (request.getYearsOfExperience() != null) {
            developer.setYearsOfExperience(request.getYearsOfExperience());
        }
        if (request.getGithubUrl() != null) {
            developer.setGithubInURL(request.getGithubUrl());
        }
        if (request.getLinkedInUrl() != null) {
            developer.setLinkedInURL(request.getLinkedInUrl());
        }
        if (request.getSkills() != null) {
            developer.setSkills(skillResolver.resolveSkills(request.getSkills()));
        }

        return DeveloperResponse.from(developerRepository.save(developer));
    }

    private void applyProfile(
            Developer developer,
            String name,
            String email,
            String phoneNumber,
            String bio,
            String city,
            Double yearsOfExperience,
            String githubUrl,
            String linkedInUrl,
            List<String> skills
    ) {
        developer.setName(name);
        developer.setEmail(email);
        developer.setPhoneNumber(phoneNumber);
        developer.setBio(bio);
        developer.setCity(city);
        developer.setYearsOfExperience(yearsOfExperience);
        developer.setGithubInURL(githubUrl);
        developer.setLinkedInURL(linkedInUrl);
        developer.setSkills(skillResolver.resolveSkills(skills));
    }

    private void ensureUniqueEmail(Long developerId, String email) {
        developerRepository.findByEmail(email)
                .filter(other -> !other.getId().equals(developerId))
                .ifPresent(other -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already in use");
                });
    }

    private void ensureUniquePhoneNumber(Long developerId, String phoneNumber) {
        developerRepository.findByPhoneNumber(phoneNumber)
                .filter(other -> !other.getId().equals(developerId))
                .ifPresent(other -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Phone number already in use");
                });
    }
}
