package dev.aflaj.test;

import dev.aflaj.Aflaj;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.util.math.random.Random;

public class ModelChecks implements ClientModInitializer {
    public void onInitializeClient() {
        if (!Boolean.getBoolean("aflaj.check")) return;
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!(client.currentScreen instanceof TitleScreen) || client.getOverlay()!=null) return;
            int count=0;
            for(var block:List.of(Aflaj.SPRING,Aflaj.CHANNEL,Aflaj.GATE)) {
                if (!I18n.hasTranslation(block.getTranslationKey())) throw new AssertionError("Missing translation "+block);
                var item=client.getItemRenderer().getModels().getModel(block.asItem());
                if(item==client.getBakedModelManager().getMissingModel()) throw new AssertionError("Missing item "+block);
                for(var state:block.getStateManager().getStates()){
                    var model=client.getBlockRenderManager().getModel(state);
                    var faces=model.getQuads(state,null,Random.create(1));
                    if(faces.isEmpty() || model==client.getBakedModelManager().getMissingModel() ||
                          faces.stream().anyMatch(q->q.getSprite().getContents().getId().getPath().equals("missingno")))
                        throw new AssertionError("Missing block model "+state);
                    count++;
                }
            }
            System.out.println("AFLAJ_MODELS_PASS "+count+" "+client.getLanguageManager().getLanguage());
            client.scheduleStop();
        });
    }
}
