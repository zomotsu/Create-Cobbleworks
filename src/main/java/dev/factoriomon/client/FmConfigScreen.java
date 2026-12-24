package dev.factoriomon.client;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import dev.factoriomon.config.FmConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.ConfigurationScreen.ConfigurationSectionScreen;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.ModConfigSpec.Range;
import net.neoforged.neoforge.common.ModConfigSpec.RestartType;
import net.neoforged.neoforge.common.TranslatableEnum;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 1.3.0: NeoForge's settings screen with headings between the options, the default value in the tooltip, and options
 * of mods that are not installed greyed out. Only the look: the files and their keys are as they were.
 */
public final class FmConfigScreen extends ConfigurationSectionScreen {
    private static final String KEY = "factoriomon.configuration.";

    public FmConfigScreen(Screen parent, ModConfig.Type type, ModConfig config, Component title) {
        super(parent, type, config, title);
    }

    private FmConfigScreen(Context parentContext, Screen parent, Map<String, Object> valueSpecs, String key,
                           Set<? extends UnmodifiableConfig.Entry> entries, Component title) {
        super(parentContext, parent, valueSpecs, key, entries, title);
    }

    private String path(String key) {
        return context.keylist().isEmpty() ? key : String.join(".", context.keylist()) + "." + key;
    }

    private boolean isRecipe() {
        return !context.keylist().isEmpty() && context.keylist().getFirst().equals("recipes");
    }

    private static boolean isMissing(String path) {
        String mod = FmConfig.NEEDS.get(path);
        return mod != null && !ModList.get().isLoaded(mod);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Override
    protected ConfigurationSectionScreen rebuild() {
        super.rebuild();
        // One row for each option, in the order of the spec; anything else is not ours to rearrange.
        if (list == null || list.children().size() != context.entries().size()) {
            return this;
        }
        List rows = list.children();
        List<Object> options = new ArrayList<>(rows);
        rows.clear();
        int i = 0;
        for (UnmodifiableConfig.Entry entry : context.entries()) {
            String heading = FmConfig.HEADINGS.get(path(entry.getKey()));
            if (heading != null) {
                Component text = Component.translatable(heading).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
                list.addSmall(new StringWidget(310, Button.DEFAULT_HEIGHT, text, font).alignLeft(), null);
            }
            rows.add(options.get(i++));
        }
        return this;
    }

    @Override
    protected MutableComponent getTranslationComponent(String key) {
        MutableComponent name = super.getTranslationComponent(key);
        return isMissing(path(key)) ? name.withStyle(ChatFormatting.GRAY) : name;
    }

    @Override
    protected Component getTooltipComponent(String key, Range<?> range) {
        MutableComponent text = Component.empty().append(super.getTooltipComponent(key, range));
        ModConfigSpec.ValueSpec spec = getValueSpec(key);
        if (spec == null) {
            return text;
        }
        text.append("\n\n").append(Component.translatable(KEY + "default", shown(spec.getDefault())).withStyle(ChatFormatting.GRAY));
        if (isRecipe()) {
            text.append("\n").append(Component.translatable(KEY + "reenter").withStyle(ChatFormatting.GRAY));
        }
        String path = path(key);
        if (isMissing(path)) {
            text.append("\n").append(Component.translatable(KEY + "needs", FmConfig.modName(FmConfig.NEEDS.get(path))).withStyle(ChatFormatting.RED));
        }
        return text;
    }

    private static Component shown(Object value) {
        return switch (value) {
            case Boolean on -> on ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF;
            case TranslatableEnum named -> named.getTranslatedName();
            default -> Component.literal(String.valueOf(value));
        };
    }

    /** Recipes load with the world. The world of somebody else's server does not read this file at all. */
    @Override
    protected void onChanged(String key) {
        super.onChanged(key);
        if (isRecipe() && minecraft != null && minecraft.hasSingleplayerServer()) {
            needsRestart = needsRestart.with(RestartType.WORLD);
        }
    }

    /** As NeoForge does it, but the section opens in this class too. */
    @Override
    protected Element createSection(String key, UnmodifiableConfig subconfig, UnmodifiableConfig subsection) {
        Element element = super.createSection(key, subconfig, subsection);
        if (element == null || element.widget() == null) {
            return element;
        }
        Button button = Button.builder(element.widget().getMessage(), b -> minecraft.setScreen(sectionCache.computeIfAbsent(key,
                        k -> new FmConfigScreen(context, this, subconfig.valueMap(), key, subsection.entrySet(),
                                Component.translatable(getTranslationKey(key))).rebuild())))
                .tooltip(Tooltip.create(getTooltipComponent(key, null))).width(Button.DEFAULT_WIDTH).build();
        return new Element(element.name(), element.tooltip(), button, false);
    }
}
