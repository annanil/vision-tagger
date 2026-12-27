package com.cs5004.visiontagger.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class SigningSecretTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withBean(JwtService.class)
            .withPropertyValues("jwt.expiry-hours=24");

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "too-short",
            "change-me-in-production-must-be-at-least-32-characters-long",
            "change-this-in-production-minimum-32-chars!!"
    })
    void refusesToStartWithoutAPrivateSecret(String secret) {
        runner.withPropertyValues("jwt.secret=" + secret)
                .run(context -> assertThat(context).getFailure()
                        .rootCause().hasMessageContaining("Set JWT_SECRET"));
    }

    @Test
    void startsWithAPrivateSecret() {
        runner.withPropertyValues("jwt.secret=test-secret-that-is-long-enough-123456")
                .run(context -> assertThat(context).hasNotFailed());
    }
}
