package com.restosuite.tenants.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.restosuite.shared.web.DomainException;
import org.junit.jupiter.api.Test;

class RucTest {

    @Test
    void acceptsValidSunatRucNumbers() {
        assertThat(new Ruc("20131312955").value()).isEqualTo("20131312955");
        assertThat(new Ruc("20601234565").value()).isEqualTo("20601234565");
        assertThat(new Ruc("20609876540").value()).isEqualTo("20609876540");
    }

    @Test
    void rejectsInvalidPrefixOrChecksum() {
        assertThatThrownBy(() -> new Ruc("20601234567")).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> new Ruc("30131312955")).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> new Ruc("12345")).isInstanceOf(DomainException.class);
    }
}
