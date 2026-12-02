package com.mizi.miztinker.client;

import org.joml.Quaternionfc;

/** Extra forearm bone on a normal ModelPart; copied together with armor/sleeve poses. */
public interface UltramanArmBone {
    Quaternionfc miztinker$getForearm();
    void miztinker$setForearm(Quaternionfc rotation);
}
