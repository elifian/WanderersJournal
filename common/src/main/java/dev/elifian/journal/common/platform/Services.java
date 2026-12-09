package dev.elifian.journal.common.platform;

import dev.elifian.journal.common.platform.services.PlatformHelper;
import dev.elifian.journal.common.platform.services.RegistryHelper;
import java.util.ServiceLoader;

public final class Services {

    public static final PlatformHelper PLATFORM = load(PlatformHelper.class);
    public static final RegistryHelper REGISTRY = load(RegistryHelper.class);

    private Services() {
    }

    private static <T> T load(Class<T> type) {
        return ServiceLoader.load(type).findFirst().orElseThrow(() -> new IllegalStateException("Missing service: " + type.getName()));
    }
}
