package com.github.yajatkaul.mega_showdown.render.layerEntities;

import com.cobblemon.mod.common.client.render.models.blockbench.PosableState;
import net.minecraft.client.Minecraft;

public class LayerEntity {
    public final PosableState state;
    public float ticks;
    protected double animSeconds = 0.0;
    protected long lastTimeNs = -1L;

    public LayerEntity(PosableState state) {
        this.state = state;
    }

    protected void updateAnimTime() {
        if (!Minecraft.getInstance().isPaused()) {
            long now = System.nanoTime();

            if (lastTimeNs != -1L) {
                double deltaSeconds = (now - lastTimeNs) / 1_000_000_000.0;
                animSeconds += deltaSeconds;
            }

            lastTimeNs = now;
        } else {
            lastTimeNs = System.nanoTime();
        }

        this.ticks = (float) (animSeconds * 20f);

        int age = (int) this.ticks;
        float pt = this.ticks - age;

        state.updateAge(age);
        state.updatePartialTicks(pt);
    }
}
