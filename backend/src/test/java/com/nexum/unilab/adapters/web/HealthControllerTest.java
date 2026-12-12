package com.nexum.unilab.adapters.web;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class HealthControllerTest {
    @Test void respondeOk() {
        assertEquals("OK", new HealthController().health().get("estado"));
    }
}
