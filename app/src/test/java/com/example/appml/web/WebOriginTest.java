package com.example.appml.web;

import org.junit.Test;
import static org.junit.Assert.*;

public class WebOriginTest {
    @Test public void onlyAcceptsConfiguredOrigin() {
        WebOrigin origin = new WebOrigin("https://example.test/");
        assertTrue(origin.contains("https://EXAMPLE.test:443/mensalidades?x=1"));
        assertFalse(origin.contains("http://example.test/"));
        assertFalse(origin.contains("https://example.test.evil.test/"));
        assertFalse(origin.contains("https://example.test@evil.test/"));
        assertFalse(origin.contains("https://example.test:8443/"));
        assertFalse(origin.contains("file:///etc/passwd"));
        assertFalse(origin.contains(null));
    }

    @Test public void respectsApplicationPathAndRoutes() {
        WebOrigin origin = new WebOrigin("https://example.test/app/");
        assertTrue(origin.contains("https://example.test/app/escalas"));
        assertFalse(origin.contains("https://example.test/another/"));
        assertFalse(origin.contains("https://example.test/app/../another/"));
        assertTrue(origin.isPath("https://example.test/app/usuarios/edit?x=1", "usuarios/edit"));
        assertEquals("https://example.test/app/usuarios/edit", origin.url("usuarios/edit"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsCleartextBase() {
        new WebOrigin("http://example.test/");
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsCredentialsInBase() {
        new WebOrigin("https://user@example.test/");
    }
}
