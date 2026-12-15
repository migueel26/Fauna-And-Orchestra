package net.migueel26.faunaandorchestra.client.entity;

import net.migueel26.faunaandorchestra.entity.custom.CrowEntity;
import net.migueel26.faunaandorchestra.entity.custom.village_trotters.Cornelius;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Pose;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class CrowRenderer extends GeoEntityRenderer<CrowEntity> {
    public CrowRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new CrowModel());
    }

    @Override
    protected float getShadowRadius(CrowEntity entity) {
        return entity.getDimensions(Pose.STANDING).width() * 0.65F;
    }
}
