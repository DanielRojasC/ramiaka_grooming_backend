package com.ramiaka.grooming.shared.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ListStatusTest {

    @Test
    void mapsToActiveColumnFilter() {
        assertThat(ListStatus.ACTIVE.activeFilter()).isTrue();
        assertThat(ListStatus.INACTIVE.activeFilter()).isFalse();
        assertThat(ListStatus.ALL.activeFilter()).isNull();
    }
}
