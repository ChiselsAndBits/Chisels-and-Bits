/* Copyright (c) 2023-2026, Marc Hermans & contributors
 * This file is licensed under a CC-BY-NC license. See the repo root for details.
 */
package mod.chiselsandbits.permissions;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import mod.chiselsandbits.api.permissions.ICheckerRegistration;
import mod.chiselsandbits.permissions.PermissionHandler;
import org.junit.jupiter.api.Test;

/**
 * Tier A (plain JVM): {@code PermissionHandler.canManipulate} never dereferences its arguments when no checkers are
 * registered, and the dummy checkers here ignore them, so every case runs with {@code null} players/accessors. This
 * exercises the handler's decision logic directly without booting Minecraft; the lambda target type still forces the
 * runtime classpath (Minecraft's {@code Player}) onto the compile path. The singleton {@link PermissionHandler} is a
 * process-global registry, so each checker is unregistered before the test ends to keep other tests isolated.
 */
class PermissionHandlerTest {

    private final PermissionHandler handler = PermissionHandler.getInstance();

    @Test
    void noCheckersShortCircuitsToAllowed() {
        assertTrue(handler.canManipulate(null, null), "with no checkers the default must be allowed");
    }

    @Test
    void anAllowCheckerKeepsAccessGranted() {
        ICheckerRegistration registration = handler.registerChecker((player, accessor) -> true);
        try {
            assertTrue(handler.canManipulate(null, null), "an always-allow checker must keep access granted");
        } finally {
            unregister(registration);
        }
        assertTrue(handler.canManipulate(null, null), "after unregistering the default (no checkers) reasserts as allowed");
    }

    @Test
    void aDenCheckerRevokesAccess() {
        ICheckerRegistration registration = handler.registerChecker((player, accessor) -> false);
        try {
            assertFalse(handler.canManipulate(null, null), "an always-deny checker must revoke access");
        } finally {
            unregister(registration);
        }
    }

    @Test
    void anyDenierOverridesAnAllower() {
        ICheckerRegistration allow = handler.registerChecker((player, accessor) -> true);
        ICheckerRegistration deny = handler.registerChecker((player, accessor) -> false);
        try {
            assertFalse(handler.canManipulate(null, null), "a single deny-checker must override an allower");
        } finally {
            unregister(deny);
            unregister(allow);
        }
    }

    /** Unregister the checker from the global singleton; a failure here is real (leaked access) so surface it. */
    private static void unregister(ICheckerRegistration registration) {
        if (registration != null) {
            try {
                registration.close();
            } catch (Exception e) {
                throw new IllegalStateException("failed to unregister permission checker", e);
            }
        }
    }
}
