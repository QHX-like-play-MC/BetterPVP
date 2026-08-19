package com.betterpvp.config;

import com.betterpvp.BetterPVPClient;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import net.minecraft.text.Text;

public class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> {
            ConfigBuilder builder = ConfigBuilder.create()
                    .setParentScreen(parent)
                    .setTitle(Text.translatable("title.betterpvp.config"))
                    .setSavingRunnable(BetterPVPClient.CONFIG::save); // 点击完成时保存配置

            ConfigCategory category = builder.getOrCreateCategory(Text.translatable("category.betterpvp.general"));
            ModConfig config = BetterPVPClient.CONFIG;

            category.addEntry(builder.entryBuilder()
                    .startBooleanToggle(Text.translatable("option.betterpvp.enable"), config.enableQuickSwitch)
                    .setDefaultValue(true)
                    .setSaveConsumer(val -> config.enableQuickSwitch = val)
                    .build());

            // 起始物品栏 (UI显示 1-9，内部存储 0-8)
            category.addEntry(builder.entryBuilder()
                    .startIntSlider(Text.translatable("option.betterpvp.startSlot"), config.startSlot + 1, 1, 9)
                    .setDefaultValue(1)
                    .setSaveConsumer(val -> config.startSlot = val - 1)
                    .build());

            // 目标物品栏 (UI显示 1-9，内部存储 0-8)
            category.addEntry(builder.entryBuilder()
                    .startIntSlider(Text.translatable("option.betterpvp.targetSlot"), config.targetSlot + 1, 1, 9)
                    .setDefaultValue(7)
                    .setSaveConsumer(val -> config.targetSlot = val - 1)
                    .build());

            category.addEntry(builder.entryBuilder()
                    .startBooleanToggle(Text.translatable("option.betterpvp.switchBack"), config.switchBack)
                    .setDefaultValue(true)
                    .setSaveConsumer(val -> config.switchBack = val)
                    .build());

            return builder.build();
        };
    }
}