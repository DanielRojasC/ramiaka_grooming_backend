package com.ramiaka.grooming.shared.persistence.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ramiaka.grooming.shared.error.enums.CommonError;
import com.ramiaka.grooming.shared.error.exception.ConflictException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;

class BaseEntityTest {

    private static final class Sample extends BaseEntity {}

    @Test
    void truncatesTimestampsToMicrosecondsOnPersist_CA14() {
        var entity = new Sample();

        entity.onPersist();

        assertThat(entity.getUpdatedAt()).isEqualTo(entity.getUpdatedAt().truncatedTo(ChronoUnit.MICROS));
        assertThat(entity.getCreatedAt()).isEqualTo(entity.getCreatedAt().truncatedTo(ChronoUnit.MICROS));
    }

    @Test
    void truncatesUpdatedAtToMicrosecondsOnUpdate_CA14() {
        var entity = new Sample();
        entity.onPersist();

        entity.onUpdate();

        assertThat(entity.getUpdatedAt()).isEqualTo(entity.getUpdatedAt().truncatedTo(ChronoUnit.MICROS));
    }

    @Test
    void versionTokenIsTheIsoUpdatedAtTruncatedToMicroseconds_CA14() {
        var entity = new Sample();
        entity.onPersist();

        var token = entity.versionToken();

        assertThat(Instant.parse(token)).isEqualTo(entity.getUpdatedAt());
        assertThat(token)
                .isEqualTo(entity.getUpdatedAt().truncatedTo(ChronoUnit.MICROS).toString());
    }

    @Test
    void verifyVersionAcceptsTheCurrentToken_R15() {
        var entity = new Sample();
        entity.onPersist();

        assertThatCode(() -> entity.verifyVersion(Instant.parse(entity.versionToken())))
                .doesNotThrowAnyException();
    }

    @Test
    void verifyVersionRejectsAStaleToken_R15() {
        var entity = new Sample();
        entity.onPersist();
        var stale = entity.getUpdatedAt().minus(1, ChronoUnit.MICROS);

        assertThatThrownBy(() -> entity.verifyVersion(stale))
                .isInstanceOfSatisfying(ConflictException.class, e -> assertThat(e.errorCode())
                        .isEqualTo(CommonError.CONCURRENT_MODIFICATION));
    }
}
