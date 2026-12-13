package com.boydti.fawe.util;

import com.boydti.fawe.FaweVersion;
import com.boydti.fawe.object.FawePlayer;

/**
 * Retains the legacy updater API for integrations built against it.
 *
 * @deprecated This build uses manual updates.
 */
@Deprecated
public class Updater {
    public synchronized String getChanges() {
        return "";
    }

    public synchronized boolean isOutdated() {
        return false;
    }

    public boolean hasPending(FawePlayer fp) {
        return false;
    }

    public synchronized void confirmUpdate(FawePlayer fp) {
    }

    public synchronized boolean installUpdate(FawePlayer fp) {
        return false;
    }

    public synchronized void getUpdate(String platform, FaweVersion currentVersion) {
    }
}
