package com.valeriotor.beyondtheveil.client.gui.research;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.valeriotor.beyondtheveil.Registration;
import com.valeriotor.beyondtheveil.client.ClientMethods;
import com.valeriotor.beyondtheveil.client.gui.elements.DoubleTextPages;
import com.valeriotor.beyondtheveil.client.gui.elements.MultiblockGrid;
import com.valeriotor.beyondtheveil.client.gui.elements.ShortcutHint;
import com.valeriotor.beyondtheveil.client.research.ResearchUtilClient;
import com.valeriotor.beyondtheveil.client.util.DataUtilClient;
import com.valeriotor.beyondtheveil.dreaming.Memory;
import com.valeriotor.beyondtheveil.lib.PlayerDataLib;
import com.valeriotor.beyondtheveil.lib.References;
import com.valeriotor.beyondtheveil.networking.GenericToServerPacket;
import com.valeriotor.beyondtheveil.networking.Messages;
import com.valeriotor.beyondtheveil.recipes.GearBenchRecipe;
import com.valeriotor.beyondtheveil.research.Research;
import com.valeriotor.beyondtheveil.research.ResearchStatus;
import com.valeriotor.beyondtheveil.research.ResearchUtil;
import com.valeriotor.beyondtheveil.rituals.bindings.Binding;
import com.valeriotor.beyondtheveil.rituals.bindings.BindingData;
import com.valeriotor.beyondtheveil.util.DataUtil;
import com.valeriotor.beyondtheveil.util.multiblocks.MultiblockSchematic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Tuple;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Blocks;

import java.util.*;

public class ResearchPageGui extends Screen {
    private final int ARROW_WIDTH = 16;
    private final int ARROW_HEIGHT = 16;
    private int arrowXOffset;
    private int arrowYOffset;

    private final ResearchStatus status;
    private final String title;
    private int titleWidth;
    private Font titleFont;
    private Font textFont;
    private List<List<FormattedCharSequence>> pages = new ArrayList<>();
    private DoubleTextPages pages2;
    private List<FormattedCharSequence> reqText;
    private Button progress;
    //private List<ResearchRecipe> recipes = new ArrayList<>();
    //private ResearchRecipe shownRecipe;
    private int page = 0;
    private int lineWidth;
    private int lineStart;
    private int pageHeight;
    private int pageLeftX;
    private int pageTopY;
    private int pageRightX;
    private int pageBottomY;
    //private List<? extends Recipe<? extends Container>> selectedRecipeGroup;
    private RecipeType selectedRecipeType;
    private int stageButtonX;
    private int[] stageButtonYs = new int[0];
    private int recipeGroupX;
    private int[] recipeGroupYs = new int[0];
    private int gridX, gridY, gridY2;//, recipePageWidth, recipePageHeight;

    private final ItemStack craftingTable = new ItemStack(Blocks.CRAFTING_TABLE);
    private final ItemStack gearBench = new ItemStack(Registration.GEAR_BENCH.get());
    private final ItemStack memorySieve = new ItemStack(Registration.MEMORY_SIEVE.get());
    private final ItemStack bricks = new ItemStack(Blocks.BRICKS);
    private final ItemStack thesis = new ItemStack(Registration.BLOOD_THESIS.get());
    private final ItemStack fist = new ItemStack(Registration.BLOOD_FIST.get());

    private static final ResourceLocation BACKGROUND = new ResourceLocation(References.MODID, "textures/gui/research_background.png");
    private static final ResourceLocation FRAME = new ResourceLocation(References.MODID, "textures/gui/research_frame.png");
    private static final ResourceLocation UNDERLINING_LEFT = new ResourceLocation(References.MODID, "textures/gui/research/underlining_left.png");
    private static final ResourceLocation UNDERLINING_RIGHT = new ResourceLocation(References.MODID, "textures/gui/research/underlining_right.png");
    public static final ResourceLocation LEFT_ARROW = new ResourceLocation(References.MODID, "textures/gui/research/left_arrow.png");
    public static final ResourceLocation RIGHT_ARROW = new ResourceLocation(References.MODID, "textures/gui/research/right_arrow.png");
    private static final ResourceLocation SELECTION1 = new ResourceLocation(References.MODID, "textures/gui/research/crafting_registry_selection_1.png");
    private static final ResourceLocation SELECTION2 = new ResourceLocation(References.MODID, "textures/gui/research/crafting_registry_selection_2.png");
    private static final ResourceLocation[] STAGES = new ResourceLocation[]{new ResourceLocation(References.MODID, "textures/gui/research/stage_1.png"),
            new ResourceLocation(References.MODID, "textures/gui/research/stage_2.png"),
            new ResourceLocation(References.MODID, "textures/gui/research/stage_3.png"),
            new ResourceLocation(References.MODID, "textures/gui/research/stage_4.png"),
            new ResourceLocation(References.MODID, "textures/gui/research/stage_5.png"),
            new ResourceLocation(References.MODID, "textures/gui/research/stage_6.png")};
    private static final ResourceLocation PAMPHLET_BACKGROUND = new ResourceLocation(References.MODID, "textures/gui/pamphlet/background.png");
    private static final ResourceLocation EN_CAPTIONS = new ResourceLocation(References.MODID, "textures/gui/pamphlet/en_captions.png");
    private static final ResourceLocation EN_TITLES = new ResourceLocation(References.MODID, "textures/gui/pamphlet/en_titles.png");
    //private static final ResourceLocation RECIPE_BACKGROUND = new ResourceLocation(References.MODID, "textures/gui/research/research_page_recipe_background.png");
    //public static final ResourceLocation CIRCLE = new ResourceLocation(References.MODID, "textures/gui/recipe_circle.png");
    private static final Set<String> BINDING_RESEARCHES = Set.of("BINDING_OVERWORLD", "BINDING_NETHER", "BINDING_END", "BINDING_ARCHE");
    private int middleSpace;
    private int blackPageHeight;
    private int blackPageWidth;
    private final List<GearBenchRecipe> gearBenchRecipes = new ArrayList<>();
    private final List<CraftingRecipe> craftingRecipes = new ArrayList<>();
    private final Map<Recipe, String> recipeToId = new HashMap<>();
    private final List<Memory> memories = new ArrayList<>();
    private final List<MultiblockSchematic> multiblocks = new ArrayList<>();
    private final List<RecipeType> recipeTypes = new ArrayList<>();
    private CraftingRegistryGui.CraftingGrid currentGrid;
    private int currentRecipeIndex;
    private int currentStage;
    private ItemStack memoryIngredient;
    private MultiblockGrid currentMultiblock;
    private float scaleFactor;
    private int imageWidth;
    private int imageHeight;
    private int pamphletZoom = 1;
    private int pamphletWidth;
    private int pamphletHeight;
    private int pamphletX;
    private int pamphletY;
    private final List<Tuple<Button, Component>> bindingButtons = new ArrayList<>();
    private ShortcutHint backPageHint;
    private ShortcutHint exitPageHint;
    private ShortcutHint backGridHint;
    private ShortcutHint exitGridHint;
    private Button copyThesisButton;
    private Button goToCraftingRegistryButton;
    private boolean hasPaper;


    public ResearchPageGui(ResearchStatus status) {
        super(Component.translatable(status.res.getName()));
        this.status = status;
        currentStage = status.getStage();
        title = Component.translatable(status.res.getName()).getString();
    }

    @Override
    public void init() {
        scaleFactor = 1;

        imageWidth = width;
        imageHeight = height;

        final double MIN_STRING_PROPORTION = 30 / 1440D;
        final double MAX_STRING_PROPORTION = 45 / 1440D;
        if (MIN_STRING_PROPORTION > 15D / imageHeight) {
            scaleFactor = (float) ((MIN_STRING_PROPORTION) / (15D / imageHeight));
        } else if (MAX_STRING_PROPORTION < 15D / imageHeight) {
            scaleFactor = (float) ((MAX_STRING_PROPORTION) / (15D / imageHeight));
        }
        int blackPageMargin = Math.min(150 * width / 1400 + 75, 200);
        pageTopY = height * blackPageMargin / 1440;
        pageBottomY = (height * (1440 - blackPageMargin)) / 1440;
        this.blackPageHeight = pageBottomY - pageTopY;
        this.blackPageWidth = blackPageHeight * 1511 / 1082;
        pageLeftX = width / 2 - blackPageWidth / 2;
        pageRightX = width / 2 + blackPageWidth / 2;
        if (pageLeftX < 20) {
            pageLeftX = 20;
            pageRightX = width - 20;
            blackPageWidth = width - 40;
            blackPageHeight = blackPageWidth * 1082 / 1511;
            pageTopY = height / 2 - blackPageHeight / 2;
            pageBottomY = height / 2 + blackPageHeight / 2;
        }

        lineWidth = (blackPageWidth * 48 / 70) / 2;
        middleSpace = (blackPageWidth / 10) / 2;
        pageHeight = blackPageHeight * 6 / 10;

        titleFont = minecraft.font;
        textFont = minecraft.font;

        titleWidth = Math.min(titleFont.width(title) * 2, (pageRightX - pageLeftX) * 9 / 10);

        arrowXOffset = (blackPageWidth * 52 / 70) / 2;
        arrowYOffset = blackPageHeight * 17 / 50;

        this.page = 0;
        pages.clear();
        //recipes.clear();
        //shownRecipe = null;
        Object[] format = getFormatting();
        Research.SubResearch stage = this.status.res.getStages()[currentStage];
        String epigraph = stage.getEpigraphKey() != null ? I18n.get(stage.getEpigraphKey(), getFormatting()) : null;
        String epigraphSource = stage.getEpigraphKey() != null ? I18n.get(stage.getEpigraphKey() + ".source", getFormatting()) : null;
        String textKey = stage.getTextKey();
        if (currentStage == 1 && status.res.getKey().equals("SNIPPET_OF_TRUTH")) {
            if (DataUtil.getBoolean(getMinecraft().player, PlayerDataLib.saved_keeper.name())) {
                textKey += ".arche";
            } else if (DataUtil.getBoolean(getMinecraft().player, PlayerDataLib.keeper_tears.name())) {
                textKey += ".cultist";
            }
        }
        String localized = I18n.get(textKey, getFormatting());
        //if (status.res.getKey().equals("FIRSTDREAMS") && status.getStage() == 2) {
        //    localized = localized.formatted(DataUtil.getBoolean(getMinecraft().player, PlayerDataLib.HELD_MEMORY_DREAM) ? "§cX§r" : " ", DataUtil.getBoolean(getMinecraft().player, PlayerDataLib.DRANK_MEMORY_DREAM) ? "§cX§r" : " ", DataUtil.getBoolean(getMinecraft().player, PlayerDataLib.REMINISCED.apply(Memory.METAL)) ? "§aV§r" : " ");
        //}
        //localized = "It feels {natural to dismiss dreams}[caption:test] as a trick of the mind, when such §rdismissal could itself be the trick.\\nThe sensation of travelling to and from the Nether felt familiar, and yet I have no recollection of any similar journey in my life. It left me with the intense feeling of plunging down, gods know how far into stone and bedrock, only to then rise right back up. A feeling I have often experienced in dreams.\\nCould I be underestimating their import? Are they born from my daily sensations, or could they tell me something §omore§r, about the world and about myself? \\nThe desire to understand swells within me. Dreams are such simple, everyday events whose true nature I never bothered to investigate, like a shallow-looking puddle whose bottom I never chose to touch. \\nBut what if it hid an ocean?";
        //TextUtil util = new TextUtil();
        //util.parseText2(localized2, lineWidth, Minecraft.getInstance().font);

        if (epigraph != null) {
            pages2 = DoubleTextPages.makePagesAndEpigraph(epigraph, epigraphSource, localized, (int) ((lineWidth * 2 + middleSpace * 2) / scaleFactor), (int) (pageHeight / scaleFactor), (int) (lineWidth / scaleFactor), Minecraft.getInstance().font);
        } else {
            pages2 = DoubleTextPages.makePages(localized, (int) ((lineWidth * 2 + middleSpace * 2) / scaleFactor), (int) (pageHeight / scaleFactor), (int) (lineWidth / scaleFactor), Minecraft.getInstance().font);
        }
        // TODO ADDENDA
        //int bHeight = this.height / 2 + (mc.gameSettings.guiScale == 3 || minecraft.gameSettings.guiScale == 0 ? 90 : 130) - 5;
        if (progress != null) {
            removeWidget(progress);
        }

        Button b = Button.builder(Component.translatable("gui.research_page.complete"), button -> {
            resetRecipe(); // TODO test
            ResearchUtilClient.progressResearchClientAndSync(status.res.getKey());
            currentStage = status.getStage();
            init();
        }).bounds(- 60, (int) (blackPageHeight * 33 / scaleFactor / 100), 120, 20).build();
        progress = addRenderableWidget(b);
        LocalPlayer p = minecraft.player;
        if (currentStage < status.getStage()) {
            progress.visible = progress.active = false;
        } else if (!status.canProgressStage(p)) {
            progress.visible = progress.active = false;
            String[] reqs = status.res.getStages()[this.status.getStage()].getRequirements();
            if (reqs != null) {
                boolean prevUnlocked = true;
                boolean darknessQuest = status.res.getKey().equals("DARKNESS");
                for (String req : reqs) {
                    if (!DataUtil.getBoolean(getMinecraft().player, req)) {
                        if (prevUnlocked || darknessQuest) {
                            MutableComponent requirement = Component.translatable("research." + req + ".text");
                            //this.reqText = minecraft.font.split(requirement, arrowXOffset * 2 - ARROW_WIDTH * 2);
                            this.reqText = minecraft.font.split(requirement, 250);
                            if (darknessQuest) {
                                break;
                            }
                        }
                        //break;
                        prevUnlocked = false;
                    } else {
                        prevUnlocked = true;
                    }
                }
            }
        }

        gearBenchRecipes.clear();
        craftingRecipes.clear();
        memories.clear();
        multiblocks.clear();
        recipeToId.clear();

        String[] recipes = status.res.getStages()[status.getStage()].getRecipes();
        for (String s : recipes) {
            String key = s.split(";")[0];
            List<Optional<? extends Recipe<?>>> optionals = ClientMethods.recipesForModItem(key);
            for (Optional<? extends Recipe<?>> recipe : optionals) {
                if (recipe.isPresent()) {
                    if (recipe.get() instanceof CraftingRecipe cr) {
                        craftingRecipes.add(cr);
                        recipeToId.put(cr, key);
                    } else if (recipe.get() instanceof GearBenchRecipe gbr) {
                        gearBenchRecipes.add(gbr);
                        recipeToId.put(gbr, key);
                    }
                }

            }
        }
        memories.addAll(status.res.getStages()[status.getStage()].getMemories());
        multiblocks.addAll(status.res.getStages()[status.getStage()].getMultiblocks());

        craftingRecipes.sort(Comparator.comparing(r -> r.getResultItem(minecraft.level.registryAccess()).getItem().getDescription().getString()));
        gearBenchRecipes.sort(Comparator.comparing(r -> r.getResultItem(minecraft.level.registryAccess()).getItem().getDescription().getString()));
        memories.sort(Comparator.comparing(m -> m.getTranslationComponent().getString()));
        multiblocks.sort(Comparator.comparing(m -> m.getTranslationComponent().getString()));

        recipeTypes.clear();
        if (status.res.getStages()[status.getStage()].isPamphlet()) {
            recipeTypes.add(RecipeType.PAMPHLET);
        }
        if (status.res.getStages()[status.getStage()].isCopyThesis()) {
            recipeTypes.add(RecipeType.COPY_THESIS);
        }
        if (BINDING_RESEARCHES.contains(status.res.getKey())) {
            recipeTypes.add(RecipeType.BINDING_POWERS);
        }
        if (!craftingRecipes.isEmpty()) {
            recipeTypes.add(RecipeType.CRAFTING_TABLE);
        }
        if (!gearBenchRecipes.isEmpty()) {
            recipeTypes.add(RecipeType.GEAR_BENCH);
        }
        if (!memories.isEmpty()) {
            recipeTypes.add(RecipeType.MEMORY);
        }
        if (!multiblocks.isEmpty()) {
            recipeTypes.add(RecipeType.MULTIBLOCK);
        }

        recipeGroupX = pageLeftX + 1420 * blackPageWidth / 1511;
        stageButtonX = pageLeftX + 111 * blackPageWidth / 1511;

        recipeGroupYs = new int[recipeTypes.size()];
        stageButtonYs = new int[status.getStage() + 1];

        for (int i = 0; i < recipeGroupYs.length; i++) {
            recipeGroupYs[i] = pageTopY + (270 + 95 * i) * blackPageHeight / 1082;
        }
        for (int i = 0; i < stageButtonYs.length; i++) {
            stageButtonYs[i] = pageTopY + (270 + 65 * i) * blackPageHeight / 1082;
        }

        //recipePageX = pageLeftX + 130 * blackPageWidth / 1511;
        //recipePageY = pageTopY + 50 * blackPageHeight / 1082;
        //recipePageWidth = 1200 * blackPageWidth / 1511;
        //recipePageHeight = 900 * blackPageHeight / 1082;

        gridX = pageLeftX + 200 * blackPageWidth / 1511;
        gridY = pageTopY + 230 * blackPageHeight / 1082;
        gridY2 = pageTopY + 100 * blackPageHeight / 1082;

        pamphletWidth = width * 4 / 5;
        pamphletHeight = pamphletWidth * 3 / 4;
        pamphletX = width / 10;
        pamphletY = (height - pamphletHeight) / 2;
        if (pamphletHeight > height * 4 / 5) {
            pamphletHeight = height * 4 / 5;
            pamphletWidth = pamphletHeight * 4 / 3;
            pamphletY = height / 10;
            pamphletX = (width - pamphletWidth) / 2;
        }

        buildBindingButtons();
        if (ResearchUtil.getResearchStage(p, "FIRSTDREAMS") >= 1) {
            if (!DataUtil.getBoolean(p, PlayerDataLib.exited_research_page.name())) {
                Component back = DataUtil.getBoolean(p, PlayerDataLib.renamed_necronomicon.name()) ? Component.translatable("gui.research_page.back_to_necro") : Component.translatable("gui.research_page.back_to_azif");
                Component exit = Component.translatable("gui.research_page.back_to_mc");
                int hintsTextWidth = Math.max(minecraft.font.width(back), minecraft.font.width(exit)) + 20;
                backPageHint = new ShortcutHint(20, back, minecraft.options.keyInventory, hintsTextWidth, 70);
                exitPageHint = new ShortcutHint(20, exit, Component.translatable("key.keyboard.escape"), hintsTextWidth, 70);
            }
            if (!DataUtil.getBoolean(p, PlayerDataLib.exited_crafting_grid.name())) {
                Component back = Component.translatable("gui.research_page.back_to_page");
                Component exit = Component.translatable("gui.research_page.back_to_mc");
                int hintsTextWidth = Math.max(minecraft.font.width(back), minecraft.font.width(exit)) + 20;
                backGridHint = new ShortcutHint(20, back, minecraft.options.keyInventory, hintsTextWidth, 70);
                exitGridHint = new ShortcutHint(20, exit, Component.translatable("key.keyboard.escape"), hintsTextWidth, 70);
            }
        }
    }

    //private void makeRecipes(String[] recipes) {
    //    for(String s : recipes) {
    //        ResearchRecipe r = ResearchRecipe.getRecipe(s);
    //        if(r != null) {
    //            this.recipes.add(r);
    //        }
    //    }
    //}


    @Override
    public void tick() {
        if (currentGrid != null) {
            currentGrid.tick();
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {

        PoseStack pose = guiGraphics.pose();
        guiGraphics.fill(0, 0, width, height, 0xFF000000);
        if (selectedRecipeType == RecipeType.PAMPHLET) {
            pose.pushPose();
            pose.translate(width / 2D, height / 2D, 0);
            float zoom = switch (pamphletZoom) {
                case 1 -> 1F;
                case 2 -> 1.25F;
                case 3 -> 1.5F;
                case 4 -> 1.75F;
                case 5 -> 2F;
                case 6 -> 2.25F;
                default -> 2.5F;
            };
            pose.scale(zoom, zoom, 1);
            if (pamphletZoom > 1) {
                pose.translate(width / 2D - mouseX, height / 2D - mouseY, 0);
            }
            guiGraphics.blit(PAMPHLET_BACKGROUND, pamphletX - width / 2, pamphletY - height / 2, pamphletWidth, pamphletHeight, 0, 0, 1600, 1200, 1600, 1200);
            RenderSystem.enableBlend();
            guiGraphics.blit(EN_CAPTIONS, pamphletX - width / 2, pamphletY - height / 2, pamphletWidth, pamphletHeight, 0, 0, 1600, 1200, 1600, 1200);
            //pose.translate(0, 0, -0.001);
            //guiGraphics.drawString(Minecraft.getInstance().font, Component.literal("No mortal (nor immortal!) human may").withStyle(Fonts.ACADEMIC_STYLE), 242, 283, 0xFF161410, false);
            guiGraphics.blit(EN_TITLES, pamphletX - width / 2, pamphletY - height / 2, pamphletWidth, pamphletHeight, 0, 0, 1600, 1200, 1600, 1200);
            pose.popPose();
            return;
        }

        if (width < 2560 && height < 1440) {
            guiGraphics.blit(BACKGROUND, 0, 0, 0, 0, width, height, 2560, 1440);
        } else {
            guiGraphics.blit(BACKGROUND, 0, 0, width, height, 0, 0, 2560, 1440, 2560, 1440);
        }

        guiGraphics.fill(pageLeftX, pageTopY, pageRightX, pageBottomY, 0x99000000);


        int frameLeftX = pageLeftX - (pageRightX - pageLeftX) * 45 / 1421;
        int frameTopY = pageTopY - (pageBottomY - pageTopY) * 45 / 992;
        int frameWidth = (pageRightX - pageLeftX) * 1511 / 1421;
        int frameHeight = (pageBottomY - pageTopY) * 1082 / 992;
        guiGraphics.blit(FRAME, frameLeftX, frameTopY, frameWidth, frameHeight, 0, 0, 1511, 1082, 1511, 1082);


        renderMainPage(pose, guiGraphics, mouseX, mouseY, partialTicks);

        int craftingTableIndex = getCraftingTableIndex();
        int gearBenchIndex = getGearBenchIndex();

        for (int i = 0; i < recipeTypes.size(); i++) {
            RecipeType recipeType = recipeTypes.get(i);
            renderSelection(pose, guiGraphics, mouseX, mouseY, i, recipeType);
        }
        if (status.getStage() > 0) {
            int hoveredStageButton = hoveredStageButton(mouseX, mouseY);
            for (int i = 0; i < status.getStage() + 1; i++) {
                renderStageButton(pose, guiGraphics, mouseX, mouseY, i, hoveredStageButton);
            }
        }
        //renderSelection(pose, guiGraphics, mouseX, mouseY, gearBenchIndex, 2);

        if (currentGrid != null) {
            pose.pushPose();
            pose.translate(gridX, gridY, 0);
            int width1 = 1500 * blackPageWidth / 1511;
            float scaleFactor = width1 / 200F;
            pose.scale(scaleFactor, scaleFactor, 1);
            currentGrid.render(pose, guiGraphics, 0xFFFFFFFF, (int) ((mouseX - gridX) / scaleFactor), (int) ((mouseY - gridY) / scaleFactor), partialTicks);
            pose.popPose();
        } else if (memoryIngredient != null) {
            int width1 = 1500 * blackPageWidth / 1511;
            float scaleFactor = width1 / 200F;
            pose.pushPose();
            float fX = frameLeftX + frameWidth / 2F;
            pose.translate(fX, frameTopY + frameHeight * 0.55F, 0);
            pose.scale(scaleFactor * 2.75F, scaleFactor * 2.75F, 1);
            guiGraphics.renderItem(memorySieve, -8, -8);
            pose.popPose();

            pose.pushPose();
            pose.translate(fX, frameTopY + frameHeight * 0.37, 0);
            pose.scale(scaleFactor, scaleFactor, 1);
            guiGraphics.renderItem(memoryIngredient, -8, -8);

            double relativeMouseX = (mouseX - fX) / scaleFactor;
            double relativeMouseY = (mouseY - (frameTopY + frameHeight * 0.37)) / scaleFactor;
            if (relativeMouseX >= -8 && relativeMouseX <= 8 && relativeMouseY >= -8 && relativeMouseY <= 8) {
                guiGraphics.renderTooltip(Minecraft.getInstance().font, memoryIngredient.getTooltipLines(Minecraft.getInstance().player, TooltipFlag.NORMAL), memoryIngredient.getTooltipImage(), (int) relativeMouseX, (int) relativeMouseY);
            }
            pose.popPose();
        } else if (currentMultiblock != null) {
            int side = currentMultiblock.getSchematic().getSideSize();
            pose.pushPose();
            int posX = width / 2 - currentMultiblock.getWidth() / 2;
            pose.translate(width / 2D, gridY2, 0);
            pose.scale(scaleFactor, scaleFactor, 1);
            pose.translate(-currentMultiblock.getWidth() / 2D, 0, 0);
            int width1 = 1500 * blackPageWidth / 1511;
            //float scaleFactor = width1 / 200F;
            //pose.scale(scaleFactor, scaleFactor, 1);
            currentMultiblock.render(pose, guiGraphics, 0xFFFFFFFF, (int) ((mouseX - width / 2) / scaleFactor) + currentMultiblock.getWidth() / 2, (int) ((mouseY - gridY2) / scaleFactor), partialTicks);
            pose.popPose();
        } else if (selectedRecipeType == RecipeType.BINDING_POWERS) {
            pose.pushPose();
            pose.translate(width / 2D, height / 2D, 0);
            pose.scale(scaleFactor, scaleFactor, 1);
            for (Tuple<Button, Component> bindingButton : bindingButtons) {
                Button b = bindingButton.getA();
                int x = b.getX() + b.getWidth() + 10;
                int y = b.getY() + 5;
                guiGraphics.drawString(font, bindingButton.getB(), x, y, 0xFFFFFFFF);
            }
            pose.popPose();
        } else if (selectedRecipeType == RecipeType.COPY_THESIS) {
            pose.pushPose();
            pose.translate(width / 2D, height / 2D, 0);
            pose.scale(scaleFactor, scaleFactor, 1);
            int x = copyThesisButton.getX() + copyThesisButton.getWidth() / 2;
            int y = copyThesisButton.getY() - 20;
            guiGraphics.drawCenteredString(Minecraft.getInstance().font, Component.translatable("research.copy_thesis"), x, y, 0xFFFFFFFF);
            if (!hasPaper) {
                guiGraphics.drawCenteredString(Minecraft.getInstance().font, Component.translatable("research.copy_thesis_paper"), x, copyThesisButton.getY() + 30, 0xFFFF7777);

            }
            pose.popPose();
        }

        //if (selectedRecipeGroup != null) {
        //    RenderSystem.disableBlend();
        //    pose.pushPose();
        //    pose.translate(0, 0, 10);
        //    guiGraphics.blit(RECIPE_BACKGROUND, recipePageX, recipePageY, recipePageWidth, recipePageHeight, 0, 0, 1200, 900, 1200, 900);
        //    pose.popPose();
        //}
        //guiGraphics.drawString(minecraft.font, String.format("X: %d, Y: %d", mouseX, mouseY), 0, 0, 0xFFFFFFFF);
        //for (int i = 0; i < status.getStage() + 1; i++) {
        //    guiGraphics.drawString(minecraft.font, String.format("X: %d, Y: %d", stageButtonX, stageButtonYs[i]), 0, (i + 1) * 20, 0xFFFFFFFF);
        //}

        if (selectedRecipeType == null) {
            if (backPageHint != null && exitPageHint != null) {
                guiGraphics.fill(0, height - 60, backPageHint.getWidth() + 40, height - 5, 0x77000000);
                pose.pushPose();
                pose.translate(20, height - 55, 0);
                backPageHint.render(pose, guiGraphics, 0xFFFFFFFF, 0, 0, partialTicks);
                pose.popPose();
                pose.pushPose();
                pose.translate(20, height - 30, 0);
                exitPageHint.render(pose, guiGraphics, 0xFFFFFFFF, 0, 0, partialTicks);
                pose.popPose();
            }
        } else {
            if (backGridHint != null && exitGridHint != null) {
                guiGraphics.fill(0, height - 60, backGridHint.getWidth() + 40, height - 5, 0x77000000);
                pose.pushPose();
                pose.translate(20, height - 55, 0);
                backGridHint.render(pose, guiGraphics, 0xFFFFFFFF, 0, 0, partialTicks);
                pose.popPose();
                pose.pushPose();
                pose.translate(20, height - 30, 0);
                exitGridHint.render(pose, guiGraphics, 0xFFFFFFFF, 0, 0, partialTicks);
                pose.popPose();
            }
        }

        pose.pushPose();
        pose.translate(width / 2D, height / 2D, 0);
        pose.scale(scaleFactor, scaleFactor, 1);
        super.render(guiGraphics, (int) ((mouseX - width / 2) / scaleFactor), (int) ((mouseY - height / 2) / scaleFactor), partialTicks);
        pose.popPose();
    }

    private void renderMainPage(PoseStack pose, GuiGraphics guiGraphics, int mouseX, int mouseY, float pPartialTick) {
        if (selectedRecipeType == null) {
            renderTitleUnderline(guiGraphics);
            renderTitle(pose, guiGraphics);
            renderPageText(pose, guiGraphics, mouseX, mouseY, pPartialTick);
        }

        //guiGraphics.drawString(font, String.format("X: %d, Y: %d", mouseX, mouseY), 10, 10, 0xFFFFFFFF);

        if ((!pages2.isFirstScreen() && selectedRecipeType == null) || (selectedRecipeType != null && currentRecipeIndex > 0)) {
            renderArrow(pose, guiGraphics, mouseX, mouseY, true);
        }
        if ((!pages2.isLastScreen() && selectedRecipeType == null) || (selectedRecipeType != null && currentRecipeIndex < getRecipeListSize() - 1)) {
            renderArrow(pose, guiGraphics, mouseX, mouseY, false);
        }


        if (!progress.visible && selectedRecipeType == null) {
            if (this.reqText != null) {
                pose.pushPose();
                pose.translate(width / 2D, height / 2D + blackPageHeight * 33D / 100, 0);
                pose.scale(scaleFactor, scaleFactor, 1);
                int i = 0;
                for (FormattedCharSequence s : this.reqText) {
                    guiGraphics.drawCenteredString(font, s, 0, (int) (0 + (i++) * 15 * scaleFactor), 0xFFFE9600);
                }
                pose.popPose();
            }
        }
    }

    private void renderArrow(PoseStack pose, GuiGraphics guiGraphics, int mouseX, int mouseY, boolean left) {
        pose.pushPose();
        pose.translate(width / 2 + (-arrowXOffset - ARROW_WIDTH / 2) * (left ? 1 : -1), height / 2 + arrowYOffset + ARROW_HEIGHT / 2, 0);
        if ((hoveringLeftArrow(mouseX, mouseY) && left) || ((hoveringRightArrow(mouseX, mouseY) && !left))) {
            pose.scale(1.5F, 1.5F, 1);
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        guiGraphics.blit(left ? LEFT_ARROW : RIGHT_ARROW, -ARROW_WIDTH / 2, -ARROW_HEIGHT / 2, ARROW_WIDTH, ARROW_HEIGHT, 0, 0, 54, 53, 54, 53);
        pose.popPose();
    }

    private void renderTitle(PoseStack pose, GuiGraphics guiGraphics) {
        pose.pushPose();
        pose.translate(width / 2, this.height / 2 - blackPageHeight * 38 / 100, 0);
        pose.scale(1.5F, 1.5F, 1);
        pose.scale(scaleFactor, scaleFactor, 1);
        guiGraphics.drawCenteredString(minecraft.font, title, 0, -10, 0xFFAAFFAA); // 10/54 to make it in proportion to the image size, 2/3 due to the scaling
        pose.popPose();
    }

    private void renderTitleUnderline(GuiGraphics guiGraphics) {
        PoseStack pose = guiGraphics.pose();
        pose.pushPose();
        int underlineTopY = height / 2 - blackPageHeight * 38 / 100;
        pose.translate(width / 2D, underlineTopY, 0);
        pose.scale(scaleFactor, scaleFactor, 1);
        guiGraphics.fill(-titleWidth / 2, 0, titleWidth / 2, 0 + 3, 0x7F344234);
        guiGraphics.fill(-titleWidth / 2, 0 + 1, titleWidth / 2, 0 + 2, 0xFF344234);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        guiGraphics.blit(UNDERLINING_LEFT, -titleWidth / 2 - 20, 0, 20, 16, 0, 0, 20, 16, 20, 16);
        guiGraphics.blit(UNDERLINING_RIGHT, +titleWidth / 2, 0, 20, 16, 0, 0, 20, 16, 20, 16);
        pose.popPose();
    }

    private void renderPageText(PoseStack pose, GuiGraphics guiGraphics, int mouseX, int mouseY, float pPartialTick) {
        pose.pushPose();
        int pX = width / 2 - lineWidth - middleSpace;
        int pY = height / 2 - blackPageHeight * 287 / 1000;
        pose.translate(pX, pY, 0);
        pose.scale(scaleFactor, scaleFactor, 1);
        pages2.render(pose, guiGraphics, 0xFFFFFFFF, (int) ((mouseX - pX) / scaleFactor), (int) ((mouseY - pY) / scaleFactor), pPartialTick);
        pose.popPose();
    }

    private int getGearBenchIndex() {
        return gearBenchRecipes.isEmpty() ? -1 : (craftingRecipes.isEmpty() ? 1 : 2);
    }

    private List<? extends Recipe<? extends Container>> getCraftingList() {
        return switch (selectedRecipeType) {
            case CRAFTING_TABLE -> craftingRecipes;
            case GEAR_BENCH -> gearBenchRecipes;
            default -> null;
        };
    }

    private int getRecipeListSize() {
        return switch (selectedRecipeType) {
            case CRAFTING_TABLE -> craftingRecipes.size();
            case GEAR_BENCH -> gearBenchRecipes.size();
            case MEMORY -> memories.size();
            case MULTIBLOCK -> multiblocks.size();
            case PAMPHLET, COPY_THESIS, BINDING_POWERS -> 1;
        };
    }

    private ItemStack getRecipeIcon(RecipeType recipeType) {
        return switch (recipeType) {
            case CRAFTING_TABLE -> craftingTable;
            case GEAR_BENCH -> gearBench;
            case MEMORY -> memorySieve;
            case MULTIBLOCK -> bricks;
            case PAMPHLET, COPY_THESIS -> thesis;
            case BINDING_POWERS -> fist;
        };
    }

    private int getCraftingTableIndex() {
        return craftingRecipes.isEmpty() ? -1 : 1;
    }

    private void renderSelection(PoseStack pose, GuiGraphics guiGraphics, int mouseX, int mouseY, int i, RecipeType recipeType) {
        // bad code today cause im tired
        if (i == -1) {
            return;
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        pose.pushPose();
        pose.translate(recipeGroupX, recipeGroupYs[i], 0);
        float factor = 2.2F * blackPageWidth / 1511;
        pose.scale(factor, factor, 1);
        guiGraphics.blit(selectedRecipeType == recipeType ? SELECTION2 : SELECTION1, -16, -16, 0, 0, 32, 32, 32, 32);
        if (hoveredSelection(mouseX, mouseY) == recipeType) {
            pose.scale(1.75F, 1.75F, 1);
        } else {
            pose.scale(1.25F, 1.25F, 1);
        }
        guiGraphics.renderItem(getRecipeIcon(recipeType), -8, -8);
        pose.popPose();
    }

    private void renderStageButton(PoseStack pose, GuiGraphics guiGraphics, int mouseX, int mouseY, int i, int hoveredStageButton) {
        if (i < stageButtonYs.length) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            pose.pushPose();
            pose.translate(stageButtonX, stageButtonYs[i], 0);
            float factor = 1.2F * blackPageWidth / 1511 * (hoveredStageButton == i ? 1.5F : 1);
            pose.scale(factor, factor, 1);
            guiGraphics.blit(STAGES[i], -16, -16, 0, 0, 32, 32, 32, 32);
            pose.popPose();
        }
    }

    private RecipeType hoveredSelection(double mouseX, double mouseY) {
        if (mouseX < recipeGroupX - 16 * scaleFactor || mouseX > recipeGroupX + 16 * scaleFactor) {
            return null;
        }
        for (int i = 0; i < recipeTypes.size(); i++) {
            if (mouseY >= recipeGroupYs[i] - 16 * scaleFactor && mouseY <= recipeGroupYs[i] + 16 * scaleFactor) {
                return recipeTypes.get(i);
            }
        }
        return null;
    }

    private int hoveredStageButton(double mouseX, double mouseY) {
        //mouseX /= scaleFactor;
        if (mouseX < stageButtonX - 12 * scaleFactor || mouseX > stageButtonX + 12 * scaleFactor || status.getStage() < 1) {
            return -1;
        }
        for (int i = 0; i < status.getStage() + 1; i++) {
            if (mouseY >= stageButtonYs[i] - 12 * scaleFactor && mouseY <= stageButtonYs[i] + 12 * scaleFactor) {
                return i;
            }
        }
        return -1;
    }

    //@Override
    //protected void actionPerformed(Button button) throws IOException {
    //    if(button.id == 0) {
    //        ResearchUtil.progressResearchClient(mc.player, status.res.getKey());
    //        this.initGui();
    //    }
    //}

    private void makeGrid() {
        Recipe<? extends Container> recipe = getCraftingList().get(currentRecipeIndex);
        int width1 = 1500 * blackPageWidth / 1511;
        float scaleFactor = width1 / 125F;
        currentGrid = new CraftingRegistryGui.CraftingGrid(width1, 300, recipe, recipe.getResultItem(minecraft.level.registryAccess()).getItem(), scaleFactor);
    }

    private void makeMemory() {
        memoryIngredient = memories.get(currentRecipeIndex).getItem();
    }

    private void makeMultiblock() {
        MultiblockSchematic schematic = multiblocks.get(currentRecipeIndex);
        int width1 = (int) (21 * schematic.getSideSize() * 3 * scaleFactor);
        currentMultiblock = new MultiblockGrid(width1, 300, schematic);
    }

    @Override
    public boolean mouseScrolled(double pMouseX, double pMouseY, double pDelta) {
        if (pDelta > 0) {
            pamphletZoom = Math.min(7, pamphletZoom + 1);
        } else if (pDelta < 0) {
            pamphletZoom = Math.max(1, pamphletZoom - 1);
        }
        return super.mouseScrolled(pMouseX, pMouseY, pDelta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {
        //if (goToCraftingRegistryButton != null) {
        //    removeWidget(goToCraftingRegistryButton);
        //    goToCraftingRegistryButton = null;
        //}
        if (selectedRecipeType == RecipeType.PAMPHLET) {
            resetRecipe();
            return true;
        }
        if (super.mouseClicked(((mouseX - width / 2D) / scaleFactor), ((mouseY - height / 2D) / scaleFactor), mouseButton))
            return true;
        //int a = this.hoveringRecipeKey(mouseX, mouseY);
        if (hoveringLeftArrow(mouseX, mouseY)) {
            leftArrowClick();
            return true;
        } else if (hoveringRightArrow(mouseX, mouseY)) {
            rightArrowClick();
            return true;
        } else if (currentMultiblock != null && currentMultiblock.mouseClicked((int) ((mouseX - width / 2) / scaleFactor) + currentMultiblock.getWidth() / 2D, mouseY - gridY2, mouseButton)) {
            return true;
        } else {
            int hoveredStageButton = hoveredStageButton(mouseX, mouseY);
            if (hoveredStageButton != -1) {
                currentStage = hoveredStageButton;
                init();
            } else {
                RecipeType recipeType = hoveredSelection(mouseX, mouseY);
                if (recipeType != null) {
                    if (recipeType != selectedRecipeType) {
                        if (goToCraftingRegistryButton != null) {
                            removeWidget(goToCraftingRegistryButton);
                            goToCraftingRegistryButton = null;
                        }
                        selectedRecipeType = recipeType;
                        currentRecipeIndex = 0;
                        memoryIngredient = null;
                        currentGrid = null;
                        currentMultiblock = null;
                        if (recipeType.grid) {
                            makeGrid();
                        } else if (recipeType == RecipeType.MEMORY) {
                            makeMemory();
                        } else if (recipeType == RecipeType.MULTIBLOCK) {
                            makeMultiblock();
                        }
                        toggleBindingButtons();
                        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
                    } else {
                        resetRecipe();
                        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
                    }
                }
            }
        }


        /*else if (hoveringSelection(mouseX, mouseY, 1)) {
            selectedRecipeGroup = getCraftingTableIndex() == 1 ? craftingRecipes : gearBenchRecipes;
            currentRecipeIndex = 0;
            makeGrid();
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
        } else if (hoveringSelection(mouseX, mouseY, 2)) {
            selectedRecipeGroup = gearBenchRecipes;
            currentRecipeIndex = 0;
            makeGrid();
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
        } else if (hoveringRecipeX(mouseX, mouseY)) {
            selectedRecipeGroup = null;
            currentGrid = null;
        }*/
        return false;
        //} else if(a != -1){
        //    this.shownRecipe = recipes.get(a);
        //} else if(this.shownRecipe == null || !this.shownRecipe.mouseClicked(this, mouseX, mouseY, mouseButton))
        //    this.shownRecipe = null;
    }

    private void resetRecipe() {
        if (goToCraftingRegistryButton != null) {
            removeWidget(goToCraftingRegistryButton);
            goToCraftingRegistryButton = null;
        }
        selectedRecipeType = null;
        currentGrid = null;
        memoryIngredient = null;
        currentMultiblock = null;
        toggleBindingButtons();
    }

    private void leftArrowClick() {
        if (selectedRecipeType == null) {
            if (!pages2.isFirstScreen()) {
                pages2.previousScreen();
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 2));
            }
        } else {
            if (currentRecipeIndex > 0) {
                currentRecipeIndex = currentRecipeIndex - 1;
                if (selectedRecipeType.grid) {
                    makeGrid();
                } else if(selectedRecipeType == RecipeType.MEMORY) {
                    makeMemory();
                }
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 2));
            }
        }
    }

    private void rightArrowClick() {
        if (selectedRecipeType == null) {
            if (!pages2.isLastScreen()) {
                pages2.nextScreen();
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 2));
            }
        } else {
            if (currentRecipeIndex < getRecipeListSize() - 1) {
                currentRecipeIndex = currentRecipeIndex + 1;
                if (selectedRecipeType.grid) {
                    makeGrid();
                } else if(selectedRecipeType == RecipeType.MEMORY) {
                    makeMemory();
                }
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 2));
            }
        }
    }

    @Override
    public boolean keyPressed(int pKeyCode, int pScanCode, int pModifiers) { // TODO
        //if(keyCode == 18)
        //if(this.shownRecipe == null)
        InputConstants.Key mouseKey = InputConstants.getKey(pKeyCode, pScanCode);
        if (this.minecraft.options.keyInventory.isActiveAndMatches(mouseKey)) {
            if (selectedRecipeType != null) {
                resetRecipe();
                if (backGridHint != null) {
                    DataUtilClient.setBooleanAndSync(PlayerDataLib.exited_crafting_grid.name(), true, false);
                }
            } else {
                minecraft.setScreen(new NecronomiconGui());
                if (backPageHint != null) {
                    DataUtilClient.setBooleanAndSync(PlayerDataLib.exited_research_page.name(), true, false);
                }
            }
        } else if (this.minecraft.options.keyLeft.matches(pKeyCode, pScanCode)) {
            leftArrowClick();
        } else if (this.minecraft.options.keyRight.matches(pKeyCode, pScanCode)) {
            rightArrowClick();
        }
        //else
//                this.shownRecipe = null;
        return super.keyPressed(pKeyCode, pScanCode, pModifiers);
    }

    private boolean hoveringLeftArrow(double mouseX, double mouseY) {
        int rightX = width / 2 - arrowXOffset;
        int topY = this.height / 2 + arrowYOffset;
        return mouseX >= rightX - ARROW_WIDTH && mouseX <= rightX && mouseY >= topY && mouseY < topY + ARROW_HEIGHT;
    }

    private boolean hoveringRightArrow(double mouseX, double mouseY) {
        int leftX = width / 2 + arrowXOffset;
        int topY = this.height / 2 + arrowYOffset;
        return mouseX >= leftX && mouseX <= leftX + ARROW_WIDTH && mouseY >= topY && mouseY <= topY + ARROW_HEIGHT;
    }

    private Object[] getFormatting() {
        if (status.res.getKey().equals("FIRSTDREAMS") && currentStage == 2)
            return new Object[]{DataUtil.getBoolean(getMinecraft().player, PlayerDataLib.held_dream.name()) ? "§cX§r" : " ", DataUtil.getBoolean(getMinecraft().player, PlayerDataLib.drank_dream.name()) ? "§cX§r" : " ", DataUtil.getBoolean(getMinecraft().player, PlayerDataLib.REMINISCED.apply(Memory.METAL.getDataName())) ? "§aV§r" : " "};
        return new Object[0];
    }


    private void buildBindingButtons() {
        String n = this.status.res.getKey();
        bindingButtons.clear();
        if (BINDING_RESEARCHES.contains(n)) {
            Binding binding = Binding.valueOf(n.substring(8));
            int y = -135;
            for (BindingData.PowerToggles value : BindingData.PowerToggles.values()) {
                if (value.getBinding() == binding) {
                    powerButton(value,  -200, y);
                    y += 35;
                }
            }
            if (binding == Binding.ARCHE) {
                y += 40;
                BindingData.ArcheDamageType[] values = BindingData.ArcheDamageType.values();
                for (int i = 0; i < values.length; i++) {
                    BindingData.ArcheDamageType archeDamageType = values[i];
                    archeButton(archeDamageType,  + (i % 2 == 0 ? -200 : 50), y);
                    if (i % 2 == 1) {
                        y += 35;
                    }
                }
            }
        }
        if (status.res.getStages()[status.getStage()].isCopyThesis()) {
            copyThesisButton = Button.builder(Component.translatable("research.copy_thesis_button"), b -> {
                //Messages.sendToServer(GenericToServerPacket.setArcheDamageType(toSet));
                //clearWidgets();
                //init();
                Messages.sendToServer(GenericToServerPacket.copyThesis());
            }).bounds( - 90, 0, 180, 20).build();
            addRenderableWidget(copyThesisButton);
        }
        toggleBindingButtons();
    }

    private void powerButton(BindingData.PowerToggles power, int x, int y) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p != null) {
            BindingData data = DataUtil.getBindingData(p);
            if (data != null && data.getBinding() == power.getBinding()) {
                Component activeText = Component.translatable("research.binding_power_enabled");
                Component inactiveText = Component.translatable("research.binding_power_disabled");
                Button button = Button.builder(data.isPowerEnabled(power) ? activeText : inactiveText, b -> {
                    data.setPowerEnabled(power, !data.isPowerEnabled(power));
                    b.setMessage(data.isPowerEnabled(power) ? activeText : inactiveText);
                    Messages.sendToServer(GenericToServerPacket.toggleBindingPower(power, data.isPowerEnabled(power)));
                }).bounds(x, y, 70, 20).build();
                bindingButtons.add(new Tuple<>(button, Component.translatable("research.binding_power." + power.name().toLowerCase())));
                addRenderableWidget(button);
            }
        }
    }

    private void archeButton(BindingData.ArcheDamageType damageType, int x, int y) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p != null) {
            BindingData data = DataUtil.getBindingData(p);
            if (data != null && data.getBinding() == Binding.ARCHE) {
                Component text;
                if (data.getSelectedType() == null) {
                    text = Component.translatable("research.arche_damage_not_chosen");
                } else if (data.getSelectedType() == damageType) {
                    text = Component.translatable("research.arche_damage_chosen");
                } else {
                    text = Component.translatable("research.arche_damage_double");
                }
                Button button = Button.builder(text, b -> {
                    BindingData.ArcheDamageType toSet;
                    if (data.getSelectedType() == damageType) {
                        toSet = null;
                    } else {
                        toSet = damageType;
                    }
                    data.setSelectedType(toSet);
                    Messages.sendToServer(GenericToServerPacket.setArcheDamageType(toSet));
                    clearWidgets();
                    init();
                }).bounds(x, y, 70, 20).build();
                bindingButtons.add(new Tuple<>(button, Component.translatable("research.binding_power.arche_damage." + damageType.name().toLowerCase())));
                addRenderableWidget(button);
            }
        }
    }

    private void toggleBindingButtons() {
        for (Tuple<Button, Component> bindingButton : bindingButtons) {
            bindingButton.getA().active = selectedRecipeType == RecipeType.BINDING_POWERS;
            bindingButton.getA().visible = selectedRecipeType == RecipeType.BINDING_POWERS;
        }
        if (copyThesisButton != null) {
            copyThesisButton.active = selectedRecipeType == RecipeType.COPY_THESIS && hasPaperInInventory();
            copyThesisButton.visible = selectedRecipeType == RecipeType.COPY_THESIS;
        }
        hasPaper = hasPaperInInventory();
        if (currentGrid != null) {
            String s = recipeToId.get(currentGrid.getRecipe());
            if (s != null) {
                goToCraftingRegistryButton = Button.builder(Component.translatable("research.go_to_registry"), b -> {
                    if (!(Minecraft.getInstance().screen instanceof CraftingRegistryGui)) {
                        CraftingRegistryGui pGuiScreen = new CraftingRegistryGui(ResearchUtil.getResearch(Minecraft.getInstance().player, "CRAFTING"));
                        Minecraft.getInstance().setScreen(pGuiScreen);
                    }
                    if (Minecraft.getInstance().screen instanceof CraftingRegistryGui cr) {
                        if (currentGrid != null) {
                            String a = recipeToId.get(currentGrid.getRecipe());
                            if (a != null && a.startsWith("beyondtheveil:")) {
                                a = a.substring("beyondtheveil:".length());
                                cr.selectEntry(a);
                            }
                        }
                    }
                }).bounds(- 90, (int) (blackPageHeight * 33 / scaleFactor / 100), 180, 20).build();

                addRenderableWidget(goToCraftingRegistryButton);
                goToCraftingRegistryButton.visible = goToCraftingRegistryButton.active = (selectedRecipeType == RecipeType.CRAFTING_TABLE || selectedRecipeType == RecipeType.GEAR_BENCH) && ResearchUtil.getResearchStage(Minecraft.getInstance().player, "CRAFTING") >= 0;
            }

        }
    }

    private boolean hasPaperInInventory() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p != null) {
            int slotMatchingItem = p.getInventory().findSlotMatchingItem(new ItemStack(Items.PAPER));
            return slotMatchingItem >= 0;
        }
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private enum RecipeType {
        CRAFTING_TABLE(true), GEAR_BENCH(true), MEMORY(false), MULTIBLOCK(false), PAMPHLET(false), BINDING_POWERS(false), COPY_THESIS(false);

        private final boolean grid;

        RecipeType(boolean grid) {
            this.grid = grid;
        }
    }

}
