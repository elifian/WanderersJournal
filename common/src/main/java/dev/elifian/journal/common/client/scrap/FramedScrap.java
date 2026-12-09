//#file-if MC >= 26.1
package dev.elifian.journal.common.client.scrap;

import org.jetbrains.annotations.Nullable;

public interface FramedScrap {

    @Nullable ScrapFrames.Drawing wanderersJournal$scrap();

    void wanderersJournal$setScrap(@Nullable ScrapFrames.Drawing scrap);
}
