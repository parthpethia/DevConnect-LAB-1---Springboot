package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectMemberRole;
import com.devconnect.DevConnect.model.Skill;

import java.time.LocalDateTime;
import java.util.List;

public class ProjectResponse {

    private Long projectId;
    private String projectTitle;
    private String projectDescription;
    private Long ownerId;
    private String ownerName;
    private List<String> techStack;
    private List<MemberSummary> members;
    private String gitHubUrl;
    private LocalDateTime projectCreatedAt;

    public ProjectResponse() {}

    public static ProjectResponse from(Project project) {
        ProjectResponse response = new ProjectResponse();
        response.setProjectId(project.getProjectId());
        response.setProjectTitle(project.getProjectTitle());
        response.setProjectDescription(project.getProjectDescription());
        if (project.getProjectOwner() != null) {
            response.setOwnerId(project.getProjectOwner().getId());
            response.setOwnerName(project.getProjectOwner().getName());
        }
        response.setTechStack(project.getTechStack() == null
                ? List.of()
                : project.getTechStack().stream()
                        .map(Skill::getName)
                        .toList());
        response.setMembers(project.getMembers() == null
                ? List.of()
                : project.getMembers().stream()
                        .map(MemberSummary::from)
                        .toList());
        response.setGitHubUrl(project.getGitHubUrl());
        response.setProjectCreatedAt(project.getProjectCreatedAt());
        return response;
    }

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }

    public String getProjectTitle() {
        return projectTitle;
    }

    public void setProjectTitle(String projectTitle) {
        this.projectTitle = projectTitle;
    }

    public String getProjectDescription() {
        return projectDescription;
    }

    public void setProjectDescription(String projectDescription) {
        this.projectDescription = projectDescription;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }

    public List<String> getTechStack() {
        return techStack;
    }

    public void setTechStack(List<String> techStack) {
        this.techStack = techStack;
    }

    public List<MemberSummary> getMembers() {
        return members;
    }

    public void setMembers(List<MemberSummary> members) {
        this.members = members;
    }

    public String getGitHubUrl() {
        return gitHubUrl;
    }

    public void setGitHubUrl(String gitHubUrl) {
        this.gitHubUrl = gitHubUrl;
    }

    public LocalDateTime getProjectCreatedAt() {
        return projectCreatedAt;
    }

    public void setProjectCreatedAt(LocalDateTime projectCreatedAt) {
        this.projectCreatedAt = projectCreatedAt;
    }

    public static class MemberSummary {

        private Long developerId;
        private String developerName;
        private ProjectMemberRole role;
        private LocalDateTime joinedAt;

        public MemberSummary() {}

        public static MemberSummary from(ProjectMember member) {
            MemberSummary summary = new MemberSummary();
            if (member.getDeveloper() != null) {
                summary.setDeveloperId(member.getDeveloper().getId());
                summary.setDeveloperName(member.getDeveloper().getName());
            }
            summary.setRole(member.getRole());
            summary.setJoinedAt(member.getJoinedAt());
            return summary;
        }

        public Long getDeveloperId() {
            return developerId;
        }

        public void setDeveloperId(Long developerId) {
            this.developerId = developerId;
        }

        public String getDeveloperName() {
            return developerName;
        }

        public void setDeveloperName(String developerName) {
            this.developerName = developerName;
        }

        public ProjectMemberRole getRole() {
            return role;
        }

        public void setRole(ProjectMemberRole role) {
            this.role = role;
        }

        public LocalDateTime getJoinedAt() {
            return joinedAt;
        }

        public void setJoinedAt(LocalDateTime joinedAt) {
            this.joinedAt = joinedAt;
        }
    }
}
