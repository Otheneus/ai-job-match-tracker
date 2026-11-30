package com.jobmatch.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(title = "AI Job-Match Tracker API", version = "1.0",
        description = "Score a CV against a job posting with an LLM, and track job applications."))
public class OpenApiConfig {}
