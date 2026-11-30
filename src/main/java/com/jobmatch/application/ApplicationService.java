package com.jobmatch.application;

import com.jobmatch.analysis.Analysis;
import com.jobmatch.analysis.AnalysisRepository;
import com.jobmatch.application.ApplicationDtos.ApplicationRequest;
import com.jobmatch.application.ApplicationDtos.ApplicationView;
import com.jobmatch.application.ApplicationDtos.Stats;
import com.jobmatch.common.ApiException;
import java.time.Clock;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ApplicationService {

    private final JobApplicationRepository repo;
    private final AnalysisRepository analyses;
    private final Clock clock;

    public ApplicationService(JobApplicationRepository repo, AnalysisRepository analyses) {
        this.repo = repo;
        this.analyses = analyses;
        this.clock = Clock.systemUTC();
    }

    @Transactional
    public ApplicationView create(ApplicationRequest req) {
        ApplicationStatus status = req.status() == null ? ApplicationStatus.APPLIED : req.status();
        JobApplication a = new JobApplication(req.company().strip(), req.role().strip(), blankToNull(req.link()),
                blankToNull(req.notes()), analysis(req.analysisId()), status, Instant.now(clock));
        return ApplicationView.of(repo.save(a), true);
    }

    @Transactional(readOnly = true)
    public List<ApplicationView> list(ApplicationStatus status) {
        List<JobApplication> rows = status == null
                ? repo.findAllByOrderByUpdatedAtDescIdDesc()
                : repo.findByStatusOrderByUpdatedAtDescIdDesc(status);
        return rows.stream().map(a -> ApplicationView.of(a, false)).toList();
    }

    @Transactional(readOnly = true)
    public ApplicationView get(long id) {
        return ApplicationView.of(find(id), true);
    }

    @Transactional
    public ApplicationView update(long id, ApplicationRequest req) {
        JobApplication a = find(id);
        a.update(req.company().strip(), req.role().strip(), blankToNull(req.link()), blankToNull(req.notes()),
                analysis(req.analysisId()), Instant.now(clock));
        return ApplicationView.of(a, true);
    }

    @Transactional
    public ApplicationView changeStatus(long id, ApplicationStatus status, String note) {
        JobApplication a = find(id);
        if (!a.moveTo(status, blankToNull(note), Instant.now(clock))) {
            throw new ApiException(HttpStatus.CONFLICT, "STATUS_UNCHANGED", "Application is already " + status);
        }
        repo.flush();
        return ApplicationView.of(a, true);
    }

    @Transactional
    public void delete(long id) {
        repo.delete(find(id));
    }

    @Transactional(readOnly = true)
    public Stats stats() {
        Map<ApplicationStatus, Long> by = new EnumMap<>(ApplicationStatus.class);
        for (ApplicationStatus s : ApplicationStatus.values()) by.put(s, 0L);
        long total = 0;
        for (Object[] row : repo.countByStatus()) {
            long n = (Long) row[1];
            by.put((ApplicationStatus) row[0], n);
            total += n;
        }
        return new Stats(total, by);
    }

    private JobApplication find(long id) {
        return repo.findById(id).orElseThrow(() -> ApiException.notFound("Application " + id));
    }

    private Analysis analysis(Long id) {
        if (id == null) return null;
        return analyses.findById(id).orElseThrow(() ->
                new ApiException(HttpStatus.BAD_REQUEST, "UNKNOWN_ANALYSIS", "Analysis " + id + " does not exist"));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.strip();
    }
}
