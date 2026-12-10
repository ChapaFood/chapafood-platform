package com.restosuite.shared.tenancy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class SchemaNameValidatorTest {

    @Test
    void mapsSlugToSafeTenantSchemaName() {
        assertThat(SchemaNameValidator.toSchemaName("cevicheria-el-puerto"))
                .isEqualTo("tenant_cevicheria_el_puerto");
    }

    @Test
    void rejectsUnsafeSchemaNames() {
        assertThatThrownBy(() -> SchemaNameValidator.requireValidSchema("public"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SchemaNameValidator.requireValidSchema("tenant_a\"; DROP TABLE users;--"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
