package com.jobmatch.analysis;

import com.jobmatch.analysis.AnalysisDtos.AnalysisResponse;
import com.jobmatch.analysis.AnalysisDtos.AnalysisSummary;
import com.jobmatch.analysis.AnalysisDtos.AnalyzeRequest;
import com.jobmatch.analysis.AnalysisDtos.LlmInfo;
import com.jobmatch.llm.LlmProvider;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@Tag(name = "Analyses", description = "Score a CV against a job posting")
public class AnalysisController {

    private final AnalysisService service;
    private final LlmProvider llm;

    public AnalysisController(AnalysisService service, LlmProvider llm) {
        this.service = service;
        this.llm = llm;
    }

    @PostMapping("/analyses")
    @Operation(summary = "Analyse a job posting against a CV",
            description = "Extracts requirements, scores the fit 0-100, lists missing skills and suggests CV edits.")
    public ResponseEntity<AnalysisResponse> analyze(@Valid @RequestBody AnalyzeRequest req) {
        Analysis a = service.analyze(req.jobText(), req.cvText());
        return ResponseEntity.created(URI.create("/api/analyses/" + a.getId())).body(AnalysisResponse.of(a));
    }

    @GetMapping("/analyses")
    @Operation(summary = "List stored analyses, newest first")
    public List<AnalysisSummary> list() {
        return service.list().stream().map(AnalysisSummary::of).toList();
    }

    @GetMapping("/analyses/{id}")
    public AnalysisResponse get(@PathVariable long id) {
        return AnalysisResponse.of(service.get(id));
    }

    @DeleteMapping("/analyses/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/llm")
    @Operation(summary = "Which LLM provider and model the server uses")
    public LlmInfo llm() {
        return new LlmInfo(llm.name(), llm.model());
    }
}
