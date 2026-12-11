package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProjectRepository extends JpaRepository<Project, Long> {

    @Query("SELECT DISTINCT p FROM Project p " +
            "LEFT JOIN FETCH p.owner " +
            "LEFT JOIN FETCH p.techStack")
    List<Project> findAllWithOwnerAndTechStack();

    @Query("SELECT p FROM Project p " +
            "LEFT JOIN FETCH p.owner " +
            "LEFT JOIN FETCH p.techStack " +
            "WHERE p.projectId = :id")
    Optional<Project> findByIdWithOwnerAndTechStack(@Param("id") Long id);

    @Query("SELECT DISTINCT p FROM Project p " +
            "LEFT JOIN FETCH p.owner " +
            "LEFT JOIN FETCH p.techStack " +
            "WHERE p.projectId IN (" +
            "SELECT p2.projectId FROM Project p2 JOIN p2.techStack s WHERE LOWER(s.name) = LOWER(:skillName))")
    List<Project> findByTechStackSkillName(@Param("skillName") String skillName);

    @Query("SELECT DISTINCT p FROM Project p " +
            "LEFT JOIN FETCH p.owner " +
            "LEFT JOIN FETCH p.techStack " +
            "WHERE p.owner.developerId = :developerId " +
            "OR p.projectId IN (" +
            "SELECT pm.project.projectId FROM ProjectMember pm WHERE pm.developer.developerId = :developerId)")
    List<Project> findByDeveloperId(@Param("developerId") Long developerId);

    @Query("SELECT DISTINCT p FROM Project p " +
            "LEFT JOIN FETCH p.members m " +
            "LEFT JOIN FETCH m.developer " +
            "WHERE p IN :projects")
    List<Project> fetchMembersForProjects(@Param("projects") Collection<Project> projects);

    @Query("SELECT p.owner.developerId, COUNT(p) FROM Project p " +
            "WHERE p.owner.developerId IN :developerIds " +
            "GROUP BY p.owner.developerId")
    List<Object[]> countProjectsByOwnerIds(@Param("developerIds") Collection<Long> developerIds);
}
