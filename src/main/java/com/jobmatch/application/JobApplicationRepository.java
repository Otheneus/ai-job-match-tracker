package com.jobmatch.application;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {

    @EntityGraph(attributePaths = "analysis")
    List<JobApplication> findAllByOrderByUpdatedAtDescIdDesc();

    @EntityGraph(attributePaths = "analysis")
    List<JobApplication> findByStatusOrderByUpdatedAtDescIdDesc(ApplicationStatus status);

    @Query("select a.status, count(a) from JobApplication a group by a.status")
    List<Object[]> countByStatus();
}
