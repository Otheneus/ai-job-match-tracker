package com.jobmatch.analysis;

import com.jobmatch.common.ApiException;
import com.jobmatch.llm.LlmProvider;
import com.jobmatch.llm.MatchResult;
import com.jobmatch.llm.ScoreCalculator;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnalysisService {

    private final AnalysisRepository repo;
    private final LlmProvider llm;

    public AnalysisService(AnalysisRepository repo, LlmProvider llm) {
        this.repo = repo;
        this.llm = llm;
    }

    /** The LLM call runs outside any transaction; only the insert is transactional (repo.save). */
    public Analysis analyze(String jobText, String cvText) {
        MatchResult result = llm.analyze(jobText, cvText);
        int coverage = ScoreCalculator.coverage(result);
        int score = ScoreCalculator.finalScore(result);
        return repo.save(new Analysis(jobText.strip(), cvText.strip(), result, score, coverage,
                llm.name(), llm.model(), Instant.now(Clock.systemUTC())));
    }

    @Transactional(readOnly = true)
    public List<Analysis> list() {
        return repo.findAllByOrderByCreatedAtDescIdDesc();
    }

    @Transactional(readOnly = true)
    public Analysis get(long id) {
        return repo.findById(id).orElseThrow(() -> ApiException.notFound("Analysis " + id));
    }

    @Transactional
    public void delete(long id) {
        repo.delete(get(id));
    }
}
