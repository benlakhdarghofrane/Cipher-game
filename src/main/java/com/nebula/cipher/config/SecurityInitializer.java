package com.nebula.cipher.config;

import org.springframework.security.web.context.AbstractSecurityWebApplicationInitializer;

/**
 * Enregistre le filtre Spring Security (springSecurityFilterChain).
 * Doit être séparé de AppInitializer.
 */
public class SecurityInitializer extends AbstractSecurityWebApplicationInitializer {
    // Pas besoin de code : la classe parente fait tout.
}
