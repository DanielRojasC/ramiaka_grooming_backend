package com.ramiaka.grooming.shared.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class LikePatternsTest {

    @Test
    void containsLowerCasesAndWrapsTerm() {
        assertThat(LikePatterns.contains("Ana PÉREZ")).isEqualTo("%ana pérez%");
    }

    @Test
    void containsEscapesWildcardsAndEscapeCharacter() {
        assertThat(LikePatterns.contains("10%_\\x")).isEqualTo("%10\\%\\_\\\\x%");
    }

    @Test
    void phoneIgnoresSpacesHyphensAndParentheses() {
        assertThat(LikePatterns.phone("(300) 123-45 67")).isEqualTo("%3001234567%");
    }

    @Test
    void phoneStillEscapesWildcards() {
        assertThat(LikePatterns.phone("%%")).isEqualTo("%\\%\\%%");
    }

    @Test
    void stripPhoneFormattingIsEmptyForSeparatorsOnly() {
        assertThat(LikePatterns.stripPhoneFormatting(" - ()")).isEmpty();
    }
}
