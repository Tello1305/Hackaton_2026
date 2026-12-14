package com.uai.hackaton_base.modules.projects.infrastructure;

import com.uai.hackaton_base.modules.projects.domain.Project;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    Optional<Project> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    @Query("select p.id from Project p")
    List<Long> findAllIds();

    /** Ids de los proyectos de los que la persona es miembro. */
    @Query("select p.id from Project p join p.members m where m.id = :userId")
    List<Long> findIdsByMember(@Param("userId") Long userId);

    @EntityGraph(attributePaths = "members")
    List<Project> findByIdInOrderByNameAsc(Collection<Long> ids);
}
