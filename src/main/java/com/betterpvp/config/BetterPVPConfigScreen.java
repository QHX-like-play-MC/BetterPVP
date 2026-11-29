package com.betterpvp.config;

import com.betterpvp.BetterPVPClient;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public class BetterPVPConfigScreen extends Screen {
    private final Screen parent;
    private final ModConfig config;

    private int selectedIndex = -1;
    private String searchQuery = "";
    private final List<String> errors = new ArrayList<>();

    private EditBox nameField;
    private Button doneButton;
    private final List<Button> instanceButtons = new ArrayList<>();

    public BetterPVPConfigScreen(Screen parent) {
        super(Component.translatable("title.betterpvp.config"));
        this.parent = parent;
        this.config = BetterPVPClient.CONFIG;
    }

    @Override
    protected void init() {
        this.clearWidgets();
        this.instanceButtons.clear();

        EditBox searchField = new EditBox(this.font, 20, 40, 110, 20, Component.literal("Search"));
        searchField.setResponder(s -> {
            this.searchQuery = s.toLowerCase();
            this.init();
        });
        this.addRenderableWidget(searchField);

        this.addRenderableWidget(Button.builder(Component.literal("+"), button -> {
            config.instances.add(new ModConfig.QuickSwitchInstance("新实例", 1, 7, true));
            selectedIndex = config.instances.size() - 1;
            this.init();
        }).bounds(135, 40, 20, 20).build());

        int yOffset = 70;
        for (int i = 0; i < config.instances.size(); i++) {
            final int index = i;
            ModConfig.QuickSwitchInstance instance = config.instances.get(i);

            if (!searchQuery.isEmpty() && !instance.name.toLowerCase().contains(searchQuery)) {
                instanceButtons.add(null);
                continue;
            }

            boolean isSelected = (selectedIndex == index);
            boolean hasError = instanceHasError(instance, index);

            String btnText = (isSelected ? "> " : "") + (instance.name.isEmpty() ? "未命名" : instance.name);
            if (hasError) btnText = "§c" + btnText;

            Button btn = Button.builder(Component.literal(btnText), button -> {
                selectedIndex = index;
                this.init();
            }).bounds(20, yOffset, 135, 20).build();

            this.addRenderableWidget(btn);
            instanceButtons.add(btn);
            yOffset += 22;
        }

        if (selectedIndex >= 0 && selectedIndex < config.instances.size()) {
            ModConfig.QuickSwitchInstance instance = config.instances.get(selectedIndex);

            nameField = new EditBox(this.font, width / 2 + 10, 60, 150, 20, Component.literal("Name"));
            nameField.setValue(instance.name);
            nameField.setResponder(s -> {
                instance.name = s;
                validateAll();
                updateUIState();
            });
            this.addRenderableWidget(nameField);

            AbstractSliderButton startSlider = new AbstractSliderButton(width / 2 + 10, 100, 150, 20, Component.literal("起始: " + instance.startSlot), (instance.startSlot - 1) / 8.0) {
                @Override
                protected void updateMessage() {
                    this.setMessage(Component.literal("起始: " + instance.startSlot));
                }
                @Override
                protected void applyValue() {
                    instance.startSlot = (int) Math.round(this.value * 8) + 1;
                    this.updateMessage();
                    validateAll();
                    updateUIState();
                }
            };
            this.addRenderableWidget(startSlider);

            AbstractSliderButton targetSlider = new AbstractSliderButton(width / 2 + 10, 130, 150, 20, Component.literal("目标: " + instance.targetSlot), (instance.targetSlot - 1) / 8.0) {
                @Override
                protected void updateMessage() {
                    this.setMessage(Component.literal("目标: " + instance.targetSlot));
                }
                @Override
                protected void applyValue() {
                    instance.targetSlot = (int) Math.round(this.value * 8) + 1;
                    this.updateMessage();
                    validateAll();
                    updateUIState();
                }
            };
            this.addRenderableWidget(targetSlider);

            // 空挥切换按钮 (y = 160)
            this.addRenderableWidget(Button.builder(
                    Component.literal("空挥切换: " + (instance.switchOnMiss ? "§a开启" : "§c关闭")),
                    button -> {
                        instance.switchOnMiss = !instance.switchOnMiss;
                        button.setMessage(Component.literal("空挥切换: " + (instance.switchOnMiss ? "§a开启" : "§c关闭")));
                    }
            ).bounds(width / 2 + 10, 160, 150, 20).build());

            // 自动切回按钮 (y = 190)
            this.addRenderableWidget(Button.builder(
                    Component.literal("自动切回: " + (instance.switchBack ? "§a开启" : "§c关闭")),
                    button -> {
                        instance.switchBack = !instance.switchBack;
                        button.setMessage(Component.literal("自动切回: " + (instance.switchBack ? "§a开启" : "§c关闭")));
                    }
            ).bounds(width / 2 + 10, 190, 150, 20).build());

            // 删除按钮 (y = 220)
            this.addRenderableWidget(Button.builder(Component.literal("§c删除该实例"), button -> {
                config.instances.remove(selectedIndex);
                selectedIndex = Math.max(-1, selectedIndex - 1);
                this.init();
            }).bounds(width / 2 + 10, 220, 150, 20).build());
        }

        validateAll();
        doneButton = Button.builder(Component.translatable("gui.done"), button -> {
            config.save();
            this.onClose();
        }).bounds(width / 2 - 155, height - 30, 150, 20).build();

        this.addRenderableWidget(doneButton);
        this.addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), button -> this.onClose())
                .bounds(width / 2 + 5, height - 30, 150, 20).build());

        updateUIState();
    }

    private void updateUIState() {
        if (doneButton != null) {
            doneButton.active = errors.isEmpty();
        }

        for (int i = 0; i < config.instances.size() && i < instanceButtons.size(); i++) {
            Button btn = instanceButtons.get(i);
            if (btn == null) continue;

            ModConfig.QuickSwitchInstance instance = config.instances.get(i);
            boolean hasError = instanceHasError(instance, i);
            String btnText = (selectedIndex == i ? "> " : "") + (instance.name.isEmpty() ? "未命名" : instance.name);
            if (hasError) btnText = "§c" + btnText;

            btn.setMessage(Component.literal(btnText));
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float delta) {
        extractor.fill(10, 30, 165, height - 40, 0x80000000);
        extractor.fill(width / 2, 30, width - 10, height - 40, 0x80000000);

        extractor.text(this.font, Component.literal("实例列表"), 20, 20, 0xFFFFFF, false);

        if (selectedIndex >= 0 && selectedIndex < config.instances.size()) {
            extractor.text(this.font, Component.literal("详细设置"), width / 2 + 10, 40, 0xFFFFFF, false);
            extractor.text(this.font, Component.literal("名称:"), width / 2 + 10, 50, 0xAAAAAA, false);
        } else {
            extractor.text(this.font, Component.literal("请在左侧选择一个实例"), width / 2 + 10, 50, 0xAAAAAA, false);
        }

        // 错误提示位置从 220 改到 250，避免和删除按钮重叠
        int errorY = 250;
        for (String error : errors) {
            extractor.text(this.font, Component.literal("§c" + error), width / 2 + 10, errorY, 0xFF5555, false);
            errorY += 12;
        }

        super.extractRenderState(extractor, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreenAndShow(this.parent);
        }
    }

    private boolean instanceHasError(ModConfig.QuickSwitchInstance instance, int index) {
        if (instance.name.trim().isEmpty()) return true;
        if (instance.startSlot == instance.targetSlot) return true;

        for (int i = 0; i < config.instances.size(); i++) {
            if (i != index && config.instances.get(i).startSlot == instance.startSlot) {
                return true;
            }
        }
        return false;
    }

    private void validateAll() {
        errors.clear();
        for (int i = 0; i < config.instances.size(); i++) {
            ModConfig.QuickSwitchInstance instance = config.instances.get(i);
            String prefix = "实例 '" + (instance.name.isEmpty() ? "未命名" : instance.name) + "': ";

            if (instance.name.trim().isEmpty()) {
                errors.add(prefix + "名称不能为空");
            }
            if (instance.startSlot == instance.targetSlot) {
                errors.add(prefix + "起始槽位和目标槽位不能相同");
            }
            for (int j = i + 1; j < config.instances.size(); j++) {
                if (config.instances.get(j).startSlot == instance.startSlot) {
                    String conflict = "起始槽位 [" + instance.startSlot + "] 冲突";
                    if (!errors.contains(conflict)) {
                        errors.add(conflict);
                    }
                }
            }
        }
    }
}
