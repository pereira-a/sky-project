package com.pereira_a.sky.common.error;

import jakarta.validation.constraints.NotNull;
import java.net.URI;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "sky.problems")
public record ProblemProperties(@NotNull URI baseUri) {}
