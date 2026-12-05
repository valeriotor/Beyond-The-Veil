package com.valeriotor.beyondtheveil.animation;

import com.google.common.base.Charsets;
import com.google.common.io.Resources;
import com.valeriotor.beyondtheveil.BeyondTheVeil;
import com.valeriotor.beyondtheveil.client.model.entity.AnimatedModel;
import it.unimi.dsi.fastutil.floats.FloatBinaryOperator;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

import java.io.IOException;
import java.util.*;
import java.util.function.Function;

public interface AnimationTemplate {


     int getId();

    String getName();

    int getLength();

    void markDirty();

    boolean matchesModel(AnimatedModel<?> model);

    class AnimationTemplateServer implements AnimationTemplate {


        private final String name;
        private final int id;

        public AnimationTemplateServer(String name, int id) {
            this.name = name;
            this.id = id;
        }

        @Override
        public int getId() {
            return id;
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public int getLength() {
            return 0;
        }

        @Override
        public void markDirty() {

        }

        @Override
        public boolean matchesModel(AnimatedModel<?> model) {
            return false;
        }
    }


}
