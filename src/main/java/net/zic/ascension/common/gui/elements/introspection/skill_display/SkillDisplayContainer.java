package net.zic.ascension.common.gui.elements.introspection.skill_display;

import net.lucent.easygui.gui.RenderableElement;
import net.lucent.easygui.gui.UIFrame;
import net.lucent.easygui.gui.textures.ITextureData;
import net.lucent.easygui.gui.textures.TextureDataSubsection;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.zic.ascension.AscensionCraft;
import net.zic.ascension.api.ascension.core.CoreRegistries;
import net.zic.ascension.api.ascension.core.skill.Skill;
import net.zic.ascension.api.ascension.core.skill.castable.CastableSkill;
import net.zic.ascension.api.ascension.core.skill.mode.ManualSkill;
import net.zic.ascension.api.ascension.core.source.AscensionOriginSourceHelper;
import net.zic.ascension.api.rpg_engine.source.OriginSource;
import net.zic.ascension.common.gui.data.ClientAscensionData;
import net.zic.ascension.common.gui.elements.general.ScrollBar;
import net.zic.ascension.common.gui.elements.general.TextInputField;
import net.zic.ascension.common.gui.elements.info.DescriptionDisplayContainer;
import net.zic.ascension.common.util.ModTags;
import net.zic.ascension.impl.core.skill.mode.ManualAbsorption;
import net.zic.ascension.client.keybind.ModKeybinds;
import net.zic.ascension.common.gui.elements.introspection.BackButton;
import net.zic.ascension.common.gui.elements.introspection.IntrospectionContainer;
import net.zic.ascension.network.SelectSkillSlotPacket;
import net.zic.ascension.network.UpdateSkillSlotPacket;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class SkillDisplayContainer extends RenderableElement {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(
            AscensionCraft.MOD_ID,
            "textures/gui/main/skill_menu/skill_menu.png"
    );

    private static final ITextureData BACKGROUND = new TextureDataSubsection(
            TEXTURE, 234, 286, 0, 40, 234, 157
    );

    private final SkillOptionsScrollBox skillOptions;
    private final DescriptionDisplayContainer selectedSkillInformation;
    private final SkillBarContainer skillBar;
    private final SkillMasteryBar masteryBar;

    private OriginSource observedSource;
    private long observedRevision = Long.MIN_VALUE;
    private List<Identifier> displayedSkills = List.of();
    private Identifier selectedSkill;
    private String searchQuery = "";

    public SkillDisplayContainer(UIFrame frame, IntrospectionContainer owner) {
        super(frame);
        setWidth(BACKGROUND.getWidth());
        setHeight(BACKGROUND.getHeight());
        getPositioning().setX(-getWidth() / 2);
        getPositioning().setY(-getHeight() / 2 + 8);

        BackButton backButton = new BackButton(frame, owner);
        backButton.getPositioning().setX(5);
        backButton.getPositioning().setY(5);
        addChild(backButton);

        skillOptions = new SkillOptionsScrollBox(frame);
        skillOptions.getPositioning().setX(6);
        skillOptions.getPositioning().setY(43);
        addChild(skillOptions);

        TextInputField searchField = new TextInputField(
                frame,
                90,
                10,
                Component.translatable("gui.ascension.introspection.search_skills"),
                32,
                this::onSearchChanged
        );
        searchField.getPositioning().setX(6);
        searchField.getPositioning().setY(28);
        addChild(searchField);

        ScrollBar skillScrollBar = new ScrollBar(frame, skillOptions, 10, skillOptions.getHeight());
        skillScrollBar.getPositioning().setX(98);
        skillScrollBar.getPositioning().setY(43);
        addChild(skillScrollBar);

        selectedSkillInformation = new DescriptionDisplayContainer(
                frame,
                90,
                83,
                Component.translatable("gui.ascension.introspection.skills"),
                Component.translatable("gui.ascension.introspection.data_unavailable")
        );
        selectedSkillInformation.getPositioning().setX(121);
        selectedSkillInformation.getPositioning().setY(49);
        addChild(selectedSkillInformation);

        masteryBar = new SkillMasteryBar(frame, this);
        masteryBar.getPositioning().setX(218);
        masteryBar.getPositioning().setY(57);
        addChild(masteryBar);

        skillBar = new SkillBarContainer(frame, this);
        skillBar.getPositioning().setX(3);
        skillBar.getPositioning().setY(154);
        skillBar.setActive(false);
        addChild(skillBar);

        addChild(new OpenActiveSelection(frame, skillBar, 96, 141));
        addChild(new TogglePassiveButton(frame, this, 128, 23));
        refreshSynchronizedState();
    }

    public Identifier getSelectedSkill() {
        return selectedSkill;
    }

    public boolean isSelectedSkill(Identifier skillId) {
        return skillId != null && skillId.equals(selectedSkill);
    }

    public void selectSkill(Identifier skillId) {
        if (skillId == null || !displayedSkills.contains(skillId)) {
            return;
        }
        selectedSkill = skillId;
        showSelectedSkill();
    }

    public void handleSlotClick(SkillSlotButton slotButton) {
        Identifier skillToAssign = getCastableSelectedSkill();
        if (skillToAssign == null) {
            //selected locally right away so a cast straight after uses the new slot
            ClientAscensionData.getSkillCastHandler().ifPresent(handler -> handler.select(slotButton.getSlot()));
            ClientPacketDistributor.sendToServer(
                    new SelectSkillSlotPacket(slotButton.getSlot())
            );
            return;
        }

        Identifier currentSkill = slotButton.getDisplayedSkill();
        ClientPacketDistributor.sendToServer(new UpdateSkillSlotPacket(
                slotButton.getSlot(),
                skillToAssign.equals(currentSkill) ? null : skillToAssign
        ));
    }

    private Identifier getCastableSelectedSkill() {
        if (selectedSkill == null) {
            return null;
        }

        return ClientAscensionData.getPlayer().map(player -> {
            Skill skill = CoreRegistries.safeAccess(
                    CoreRegistries.SKILL_REGISTRY,
                    selectedSkill,
                    player.registryAccess()
            );
            return skill instanceof CastableSkill ? selectedSkill : null;
        }).orElse(null);
    }

    private void refreshSynchronizedState() {
        OriginSource source = ClientAscensionData.getSource().orElse(null);


        observedSource = source;

        if (source == null) {
            displayedSkills = List.of();
            selectedSkill = null;
            skillOptions.setSkills(this, displayedSkills);
            showInformation(
                    Component.translatable("gui.ascension.introspection.skills"),
                    Component.translatable("gui.ascension.introspection.data_unavailable")
            );
            return;
        }

        List<Identifier> ownedSkills = AscensionOriginSourceHelper.getSkills(source).stream()
                .filter(id -> ModTags.Skills.isListed(id, source.getRegistryAccess()))
                //shown in the manual's own description instead
                .filter(id -> ManualAbsorption.absorbedBy(source, id) == null)
                .sorted(Comparator.comparing(Identifier::toString))
                .toList();
        List<Identifier> skills = filterBySearch(ownedSkills, source);

        if (!skills.equals(displayedSkills)) {
            displayedSkills = skills;
            skillOptions.setSkills(this, skills);
        }

        if (skills.isEmpty()) {
            selectedSkill = null;
            if (ownedSkills.isEmpty()) {
                showInformation(
                        Component.translatable("gui.ascension.introspection.no_skills"),
                        Component.translatable("gui.ascension.introspection.no_skills_description")
                );
            } else {
                showInformation(
                        Component.translatable("gui.ascension.introspection.no_matching_skills"),
                        Component.translatable("gui.ascension.introspection.no_matching_skills_description")
                );
            }
            return;
        }

        if (selectedSkill == null || !skills.contains(selectedSkill)) {
            selectedSkill = skills.getFirst();
        }
        showSelectedSkill();
    }

    private void onSearchChanged(String value) {
        searchQuery = value.strip().toLowerCase(Locale.ROOT);
        refreshSynchronizedState();
    }

    //matches the translated name, names starting with the query come first
    private List<Identifier> filterBySearch(List<Identifier> skills, OriginSource source) {
        if (searchQuery.isEmpty()) {
            return skills;
        }

        Map<Identifier, String> names = new HashMap<>();
        for (Identifier skillId : skills) {
            Skill skill = CoreRegistries.safeAccess(
                    CoreRegistries.SKILL_REGISTRY,
                    skillId,
                    source.getRegistryAccess()
            );
            String name = skill == null ? skillId.toString() : skill.getName().getString();
            names.put(skillId, name.toLowerCase(Locale.ROOT));
        }

        return skills.stream()
                .filter(skillId -> names.get(skillId).contains(searchQuery))
                .sorted(Comparator.comparing((Identifier skillId) -> !names.get(skillId).startsWith(searchQuery)))
                .toList();
    }

    private void showSelectedSkill() {
        if (selectedSkill == null) {
            showInformation(
                    Component.translatable("gui.ascension.introspection.no_skills"),
                    Component.translatable("gui.ascension.introspection.no_skills_description")
            );
            return;
        }

        ClientAscensionData.getPlayer().ifPresentOrElse(player -> {
            Skill skill = CoreRegistries.safeAccess(
                    CoreRegistries.SKILL_REGISTRY,
                    selectedSkill,
                    player.registryAccess()
            );
            if (skill == null) {
                showInformation(
                        Component.literal(selectedSkill.toString()),
                        Component.translatable("gui.ascension.introspection.missing_registry_entry")
                );
                return;
            }

            Component description = skill.getDescription() == null
                    ? Component.empty()
                    : skill.getDescription();
            if (skill instanceof CastableSkill) {
                description = Component.empty()
                        .append(description);
            }
            //how to reach the mode wheel, shown first so it isn't lost under a long description
            if (skill instanceof ManualSkill manual && manual.isManual()) {
                description = Component.empty()
                        .append(Component.translatable("gui.ascension.introspection.manual_modes_hint",
                                Component.keybind(ModKeybinds.OPEN_SKILL_WHEEL.getName())).withStyle(ChatFormatting.GRAY))
                        .append(CommonComponents.NEW_LINE).append(CommonComponents.NEW_LINE)
                        .append(description);
            }
            OriginSource source = ClientAscensionData.getSource().orElse(null);
            if (source != null) {
                description = withAbsorbedPassives(description, source, player.registryAccess());
            }
            showInformation(skill.getName(), description);
        }, () -> showInformation(
                Component.literal(selectedSkill.toString()),
                Component.translatable("gui.ascension.introspection.data_unavailable")
        ));
    }

    //lists the always-on passives the manual absorbed, each with its name and description
    private Component withAbsorbedPassives(Component description, OriginSource source, RegistryAccess access) {
        List<Identifier> absorbed = ManualAbsorption.absorbed(source, selectedSkill);
        if (absorbed.isEmpty()) {
            return description;
        }
        MutableComponent text = Component.empty().append(description)
                .append(CommonComponents.NEW_LINE).append(CommonComponents.NEW_LINE)
                .append(Component.translatable("gui.ascension.introspection.manual_effects").withStyle(ChatFormatting.GOLD));
        for (int i = 0; i < absorbed.size(); i++) {
            Skill passive = CoreRegistries.safeAccess(CoreRegistries.SKILL_REGISTRY, absorbed.get(i), access);
            if (passive == null) {
                continue;
            }
            text.append(CommonComponents.NEW_LINE).append(CommonComponents.NEW_LINE)
                    .append(passive.getName().copy().withStyle(ChatFormatting.YELLOW));
            if (passive.getDescription() != null) {
                text.append(CommonComponents.NEW_LINE).append(passive.getDescription());
            }
        }
        return text;
    }

    private void showInformation(Component title, Component description) {
        selectedSkillInformation.setInformation(title, description);
    }

    @Override
    public void renderTick(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {
        refreshSynchronizedState();
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        BACKGROUND.render(graphics);
    }
}
