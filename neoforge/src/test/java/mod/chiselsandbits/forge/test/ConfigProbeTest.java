/* Copyright (c) 2023-2026, Marc Hermans & contributors
 * This file is licensed under a CC-BY-NC license. See the repo root for details.
 */
package mod.chiselsandbits.forge.test;

import mod.chiselsandbits.config.CommonConfiguration;
import mod.chiselsandbits.config.ServerConfiguration;
import org.junit.jupiter.api.Test;

/** throwaway probe: does config construction work in Minecraft-booted JUnit (tier B)? */
class ConfigProbeTest {
    @Test
    void constructServer() {
        String msg = "UNINIT";
        try {
            var o = new ServerConfiguration();
            var ic = (mod.chiselsandbits.api.config.ICommonConfiguration) o;
            msg = "OK getEnableHelp=" + ic.getEnableHelp() + " getBitSizeSupplier=" + ((ServerConfiguration) o).getBitSize().get();
        } catch (Throwable t) {
            Throwable c = t;
            StringBuilder sb = new StringBuilder("FAIL ");
            while (c != null) { sb.append(c.getClass().getName()).append(": ").append(c.getMessage()); c = c.getCause(); if (sb.length() > 400) break; }
            msg = sb.toString();
        }
        org.junit.jupiter.api.Assertions.fail("SERVER_PROBE[" + msg + "]");
    }
    @Test
    void constructCommon() {
        String msg = "UNINIT";
        try {
            var o = new CommonConfiguration();
            var ic = (mod.chiselsandbits.api.config.ICommonConfiguration) o;
            msg = "OK getEnableHelp=" + ic.getEnableHelp() + " getBlockSaveThreadCount=" + ic.getBlockSaveThreadCount();
        } catch (Throwable t) {
            Throwable c = t;
            StringBuilder sb = new StringBuilder("FAIL ");
            while (c != null) { sb.append(c.getClass().getName()).append(": ").append(c.getMessage()); c = c.getCause(); if (sb.length() > 400) break; }
            msg = sb.toString();
        }
        org.junit.jupiter.api.Assertions.fail("COMMON_PROBE[" + msg + "]");
    }
}
