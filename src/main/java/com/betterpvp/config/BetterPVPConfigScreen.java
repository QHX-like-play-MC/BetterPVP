package com.betterpvp.config;

import com.betterpvp.BetterPVPClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public class BetterPVPConfigScreen extends Screen {
    private final Screen parent;
    private final ModConfig config;

    private int selectedIndex = -1;
    private String searchQuery = "";
    private final List<String> errors = new ArrayList<>();

    private TextFieldWidget nameField;
    private ButtonWidget doneButton;
    private final List<ButtonWidget> instanceButtons = new ArrayList<>();

    public BetterPVPConfigScreen(Screen parent) {
        super(Text.translatable("title.betterpvp.config"));
        this.parent = parent;
        this.config = BetterPVPClient.CONFIG;
    }

    @Override
    protected void init() {
        this.clearChildren();
        this.instanceButtons.clear();

        TextFieldWidget searchField = new TextFieldWidget(this.textRenderer, 20, 40, 110, 20, Text.literal("Search"));
        searchField.setChangedListener(s -> {
            this.searchQuery = s.toLowerCase();
            this.init();
        });
        this.addDrawableChild(searchField);

        this.addDrawableChild(ButtonWidget.builder(Text.literal("+"), button -> {
            config.instances.add(new ModConfig.QuickSwitchInstance("新实例", 1, 7, true));
            selectedIndex = config.instances.size() - 1;
            this.init();
        }).dimensions(135, 40, 20, 20).build());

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

            ButtonWidget btn = ButtonWidget.builder(Text.literal(btnText), button -> {
                selectedIndex = index;
                this.init();
            }).dimensions(20, yOffset, 135, 20).build();

            this.addDrawableChild(btn);
            instanceButtons.add(btn);
            yOffset += 22;
        }

        if (selectedIndex >= 0 && selectedIndex < config.instances.size()) {
            ModConfig.QuickSwitchInstance instance = config.instances.get(selectedIndex);

            nameField = new TextFieldWidget(this.textRenderer, width / 2 + 10, 60, 150, 20, Text.literal("Name"));
            nameField.setText(instance.name);
            nameField.setChangedListener(s -> {
                instance.name = s;
                validateAll();
                updateUIState();
            });
            this.addDrawableChild(nameField);

            SliderWidget startSlider = new SliderWidget(width / 2 + 10, 100, 150, 20, Text.literal("起始: " + instance.startSlot), (instance.startSlot - 1) / 8.0) {
                @Override
                protected void updateMessage() {
                    this.setMessage(Text.literal("起始: " + instance.startSlot));
                }
                @Override
                protected void applyValue() {
                    instance.startSlot = (int) Math.round(this.value * 8) + 1;
                    this.updateMessage();
                    validateAll();
                    updateUIState();
                }
            };
            this.addDrawableChild(startSlider);

            SliderWidget targetSlider = new SliderWidget(width / 2 + 10, 130, 150, 20, Text.literal("目标: " + instance.targetSlot), (instance.targetSlot - 1) / 8.0) {
                @Override
                protected void updateMessage() {
                    this.setMessage(Text.literal("目标: " + instance.targetSlot));
                }
                @Override
                protected void applyValue() {
                    instance.targetSlot = (int) Math.round(this.value * 8) + 1;
                    this.updateMessage();
                    validateAll();
                    updateUIState();
                }
            };
            this.addDrawableChild(targetSlider);

            // 新增：空挥切换按钮 (y = 160)
            this.addDrawableChild(ButtonWidget.builder(
                    Text.literal("空挥切换: " + (instance.switchOnMiss ? "§a开启" : "§c关闭")),
                    button -> {
                        instance.switchOnMiss = !instance.switchOnMiss;
                        button.setMessage(Text.literal("空挥切换: " + (instance.switchOnMiss ? "§a开启" : "§c关闭")));
                    }
            ).dimensions(width / 2 + 10, 160, 150, 20).build());

            // 自动切回按钮 (y = 190)
            this.addDrawableChild(ButtonWidget.builder(
                    Text.literal("自动切回: " + (instance.switchBack ? "§a开启" : "§c关闭")),
                    button -> {
                        instance.switchBack = !instance.switchBack;
                        button.setMessage(Text.literal("自动切回: " + (instance.switchBack ? "§a开启" : "§c关闭")));
                    }
            ).dimensions(width / 2 + 10, 190, 150, 20).build());

            // 删除按钮 (y = 220)
            this.addDrawableChild(ButtonWidget.builder(Text.literal("§c删除该实例"), button -> {
                config.instances.remove(selectedIndex);
                selectedIndex = Math.max(-1, selectedIndex - 1);
                this.init();
            }).dimensions(width / 2 + 10, 220, 150, 20).build());
        }

        validateAll();
        doneButton = ButtonWidget.builder(Text.translatable("gui.done"), button -> {
            config.save();
            this.close();
        }).dimensions(width / 2 - 155, height - 30, 150, 20).build();

        this.addDrawableChild(doneButton);
        this.addDrawableChild(ButtonWidget.builder(Text.translatable("gui.cancel"), button -> this.close())
                .dimensions(width / 2 + 5, height - 30, 150, 20).build());

        updateUIState();
    }

    private void updateUIState() {
        if (doneButton != null) {
            doneButton.active = errors.isEmpty();
        }

        for (int i = 0; i < config.instances.size() && i < instanceButtons.size(); i++) {
            ButtonWidget btn = instanceButtons.get(i);
            if (btn == null) continue;

            ModConfig.QuickSwitchInstance instance = config.instances.get(i);
            boolean hasError = instanceHasError(instance, i);
            String btnText = (selectedIndex == i ? "> " : "") + (instance.name.isEmpty() ? "未命名" : instance.name);
            if (hasError) btnText = "§c" + btnText;

            btn.setMessage(Text.literal(btnText));
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(10, 30, 165, height - 40, 0x80000000);
        context.fill(width / 2, 30, width - 10, height - 40, 0x80000000);

        context.drawText(this.textRenderer, "实例列表", 20, 20, 0xFFFFFF, false);

        if (selectedIndex >= 0 && selectedIndex < config.instances.size()) {
            context.drawText(this.textRenderer, "详细设置", width / 2 + 10, 40, 0xFFFFFF, false);
            context.drawText(this.textRenderer, "名称:", width / 2 + 10, 50, 0xAAAAAA, false);
        } else {
            context.drawText(this.textRenderer, "请在左侧选择一个实例", width / 2 + 10, 50, 0xAAAAAA, false);
        }

        // 错误提示位置从 220 改到 250，避免和删除按钮重叠
        int errorY = 250;
        for (String error : errors) {
            context.drawText(this.textRenderer, "§c" + error, width / 2 + 10, errorY, 0xFF5555, false);
            errorY += 12;
        }

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        if (this.client != null) {
            this.client.setScreen(this.parent);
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