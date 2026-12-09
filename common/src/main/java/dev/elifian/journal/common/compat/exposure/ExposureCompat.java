//#file-if MC < 26.1
package dev.elifian.journal.common.compat.exposure;

import dev.elifian.journal.common.api.JournalApi;

public final class ExposureCompat {

    private ExposureCompat() {
    }

    public static void install() {
        JournalApi.registerPhotoSource(new ExposurePhotoSource());
    }
}
