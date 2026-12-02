package com.mizi.miztinker.tcon_gun;

import net.minecraftforge.fml.ModList;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;

/** Shared optional-content gate; this class must not reference Tinkers Guns classes. */
public final class TconGunCompat {
    private TconGunCompat() {}

    public static boolean isLoaded() {
        ModList mods = ModList.get();
        return mods.isLoaded("tconguns") && mods.getModContainerById("tconguns")
            .map(container -> container.getModInfo().getVersion()
                .compareTo(new DefaultArtifactVersion("0.1.0")) >= 0)
            .orElse(false);
    }
}
