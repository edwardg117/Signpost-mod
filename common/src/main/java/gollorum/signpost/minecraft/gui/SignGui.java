package gollorum.signpost.minecraft.gui;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.Lists;
import gollorum.signpost.PlayerHandle;
import gollorum.signpost.Signpost;
import gollorum.signpost.blockpartdata.Overlay;
import gollorum.signpost.blockpartdata.types.*;
import gollorum.signpost.minecraft.block.PostBlock;
import gollorum.signpost.minecraft.block.tiles.PostTile;
import gollorum.signpost.minecraft.gui.utils.*;
import gollorum.signpost.minecraft.gui.widgets.*;
import gollorum.signpost.minecraft.rendering.FlippableModel;
import gollorum.signpost.minecraft.utils.LangKeys;
import gollorum.signpost.mixin.ScreenAccessor;
import gollorum.signpost.networking.PacketHandler;
import gollorum.signpost.utils.*;
import gollorum.signpost.utils.math.Angle;
import gollorum.signpost.utils.math.geometry.Vector3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

public class SignGui extends ExtendedScreen {

    private enum SignType {
        Wide, Short, Large
    }

    private static final TextureSize typeSelectionButtonsTextureSize = TextureResource.signTypeSelection.size;
    private static final TextureSize typeSelectionButtonsSize = new TextureSize(typeSelectionButtonsTextureSize.width * 2, typeSelectionButtonsTextureSize.height * 2);
    private static final int typeSelectionButtonsSpace = (int) (typeSelectionButtonsSize.width * 0.3f);

    private static final int typeSelectionButtonsY = 15;
    private static final float typeSelectionButtonsScale = 0.66f;
    private static final float overlayButtonsScale = 0.5f;

    private static final int centralAreaHeight = 110;
    private static final int centerGap = 15;

    final int inputSignsScale = 5;

    private LockIconButton lockButton;

    private TextDisplay rotationLabel;
    private AngleInputBox rotationInputField;

    private final ItemStack itemToDropOnBreak;

    private static final TextureSize buttonsSize = new TextureSize(98, 20);

    private SignType selectedType = null;
    private final PostTile tile;
    private final ItemStack itemStack;

    private final PostBlock.ModelType modelType;
    private final Vector3 localHitPos;

    private final Optional<SignBlockPart> oldSign;
    private final Optional<PostTile.TilePartInfo> oldTilePartInfo;

    private final List<Flippable> widgetsToFlip = new ArrayList<>();

    private InputBox wideSignInputBox;
    private InputBox shortSignInputBox;

    private List<InputBox> largeSignInputBoxes;

    private List<InputBox> allSignInputBoxes;

    private GuiModelRenderer wideSignRenderer;
    private GuiModelRenderer shortSignRenderer;
    private GuiModelRenderer largeSignRenderer;
    private GuiModelRenderer currentSignRenderer;

    @Nullable
    private InputBox currentSignInputBox;
    private ColorInputBox colorInputBox;

    private Optional<Overlay> selectedOverlay;
    private final List<ModelButton> overlaySelectionButtons = new ArrayList<>();

    private boolean hasBeenInitialized = false;

    public static void display(PostTile tile, PostBlock.ModelType modelType, Vector3 localHitPos, ItemStack itemToDropOnBreak) {
        Minecraft.getInstance().setScreen(new SignGui(tile, modelType, localHitPos, itemToDropOnBreak));
    }

    public static void display(PostTile tile, SignBlockPart oldSign, Vector3 oldOffset, PostTile.TilePartInfo oldTilePartInfo) {
        if(oldSign.hasThePermissionToEdit(tile, Minecraft.getInstance().player))
            Minecraft.getInstance().setScreen(new SignGui(tile, oldSign, oldOffset, oldTilePartInfo));
    }

    public SignGui(PostTile tile, PostBlock.ModelType modelType, Vector3 localHitPos, ItemStack itemToDropOnBreak) {
        super(Component.translatable(LangKeys.signGuiTitle));
        this.tile = tile;
        this.modelType = modelType;
        this.localHitPos = localHitPos;
        this.itemToDropOnBreak = itemToDropOnBreak;
        oldSign = Optional.empty();
        oldTilePartInfo = Optional.empty();
        itemStack = new ItemStack(tile.getBlockState().getBlock().asItem());
    }

    public SignGui(PostTile tile, SignBlockPart oldSign, Vector3 oldOffset, PostTile.TilePartInfo oldTilePartInfo) {
        super(Component.translatable(LangKeys.signGuiTitle));
        this.tile = tile;
        this.modelType = oldSign.getModelType();
        this.localHitPos = oldOffset;
        this.itemToDropOnBreak = oldSign.getItemToDropOnBreak();
        this.oldSign = Optional.of(oldSign);
        this.oldTilePartInfo = Optional.of(oldTilePartInfo);
        itemStack = new ItemStack(tile.getBlockState().getBlock().asItem());
    }

    @Override
    protected void init() {
        isClosed = false;
        SignType currentType;
        NameProvider[] currentText;
        boolean isFlipped;
        int currentColor;
        Angle currentAngle;
        if(hasBeenInitialized) {
            currentType = selectedType;
            currentText = switch (currentType) {
                case Short -> new NameProvider[]{asNameProvider(shortSignInputBox.getValue())};
                case Large -> largeSignInputBoxes.stream().map(InputBox::getValue).map(this::asNameProvider).toArray(NameProvider[]::new);
                default -> new NameProvider[]{asNameProvider(wideSignInputBox.getValue())};
            };
            isFlipped = widgetsToFlip.get(0).isFlipped();
            widgetsToFlip.clear();
            currentColor = colorInputBox.getCurrentColor();
            currentAngle = rotationInputField.getCurrentAngle();
        } else {
            if(oldSign.isPresent()) {
                if(oldSign.get() instanceof LargeSignBlockPart) {
                    currentType = SignType.Large;
                    LargeSignBlockPart sign = (LargeSignBlockPart) oldSign.get();
                    currentText = sign.getText();
                }
                else if(oldSign.get() instanceof SmallShortSignBlockPart) {
                    currentType = SignType.Short;
                    currentText = new NameProvider[]{((SmallShortSignBlockPart) oldSign.get()).getText()};
                }
                else {
                    currentType = SignType.Wide;
                    currentText = new NameProvider[]{((SmallWideSignBlockPart) oldSign.get()).getText()};
                }
                isFlipped = oldSign.get().isFlipped();
                currentColor = oldSign.get().getColor();
                currentAngle = oldSign.get().getAngle().get();
                selectedOverlay = oldSign.get().getOverlay();
            } else {
                currentType = SignType.Wide;
                currentText = new NameProvider[]{new NameProvider.Literal("")};
                isFlipped = true;
                currentColor = 0;
                currentAngle = Angle.ZERO;
                selectedOverlay = Optional.empty();
            }
        }
        super.init();
        selectedType = null;

        int signTypeSelectionTopY = typeSelectionButtonsY;
        int centerOffset = (typeSelectionButtonsSize.width + typeSelectionButtonsSpace) / 2;

        var postTexture = tile.getParts().stream()
            .filter(p -> p.blockPart instanceof PostBlockPart)
            .map(p -> ((PostBlockPart)p.blockPart).getTexture())
            .findFirst().orElse(tile.modelType.postTexture);
        var mainTexture = oldSign.map(SignBlockPart::getMainTexture).orElse(modelType.mainTexture);
        var secondaryTexture = oldSign.map(SignBlockPart::getSecondaryTexture).orElse(modelType.secondaryTexture);

        FlippableModel postModel = FlippableModel.loadSymmetrical(PostModelResources.postLocation, postTexture.location());
        FlippableModel wideModel = FlippableModel.loadFrom(
            PostModelResources.wideLocation, PostModelResources.wideFlippedLocation, mainTexture.location(), secondaryTexture.location()
        );
        FlippableModel shortModel = FlippableModel.loadFrom(
            PostModelResources.shortLocation, PostModelResources.shortFlippedLocation, mainTexture.location(), secondaryTexture.location()
        );
        FlippableModel largeModel = FlippableModel.loadFrom(
            PostModelResources.largeLocation, PostModelResources.largeFlippedLocation, mainTexture.location(), secondaryTexture.location()
        );

        addRenderableWidget(
            new ModelButton(
                TextureResource.signTypeSelection,
                new Point(getCenterX() - centerOffset, signTypeSelectionTopY),
                typeSelectionButtonsScale,
                Rect.XAlignment.Center, Rect.YAlignment.Top,
                rect -> rect.withPoint(p -> p.add(-4, 0)).scaleCenter(0.75f),
                this::switchToWide,
                new ModelButton.ModelData(postModel, 0, -0.5f, itemStack, RenderType.solid(), new int[]{colorFrom(postTexture.tint())}),
                new ModelButton.ModelData(wideModel, 0, 0.25f, itemStack, RenderType.solid(), new int[]{colorFrom(mainTexture.tint()), colorFrom(secondaryTexture.tint())})
            )
        );

        addRenderableWidget(
            new ModelButton(
                TextureResource.signTypeSelection,
                new Point(getCenterX(), signTypeSelectionTopY),
                typeSelectionButtonsScale,
                Rect.XAlignment.Center, Rect.YAlignment.Top,
                rect -> rect.withPoint(p -> p.add(-11, 0)).scaleCenter(0.75f),
                this::switchToShort,
                new ModelButton.ModelData(postModel, 0, -0.5f, itemStack, RenderType.solid(), new int[]{colorFrom(postTexture.tint())}),
                new ModelButton.ModelData(shortModel, 0, 0.25f, itemStack, RenderType.solid(), new int[]{colorFrom(mainTexture.tint()), colorFrom(secondaryTexture.tint())})
            )
        );

        addRenderableWidget(
            new ModelButton(
                TextureResource.signTypeSelection,
                new Point(getCenterX() + centerOffset, signTypeSelectionTopY),
                typeSelectionButtonsScale,
                Rect.XAlignment.Center, Rect.YAlignment.Top,
                rect -> rect.withPoint(p -> p.add(-3, 0)).scaleCenter(0.75f),
                this::switchToLarge,
                new ModelButton.ModelData(postModel, 0, -0.5f, itemStack, RenderType.solid(), new int[]{colorFrom(postTexture.tint())}),
                new ModelButton.ModelData(largeModel, 0, 0, itemStack, RenderType.solid(), new int[]{colorFrom(mainTexture.tint()), colorFrom(secondaryTexture.tint())})
            )
        );

        Rect doneRect = new Rect(new Point(getCenterX(), height - typeSelectionButtonsY), buttonsSize, Rect.XAlignment.Center, Rect.YAlignment.Bottom);
        Button doneButton;
        if(oldSign.isPresent()){
            int buttonsWidth = doneRect.width;
            doneButton = Button.builder(
                Component.translatable(LangKeys.done),
                b -> done()
            ).bounds(getCenterX() + centerGap / 2, doneRect.point.y, buttonsWidth, doneRect.height).build();
            Button removeSignButton = Button.builder(
                Component.translatable(LangKeys.removeSign),
                b -> removeSign()
            ).bounds(getCenterX() - centerGap / 2 - buttonsWidth, doneRect.point.y, buttonsWidth, doneRect.height).build();
            ((IColorableButton)removeSignButton).signpost$overrideColor(Colors.invalid);
            addRenderableWidget(removeSignButton);
        } else {
            doneButton = Button.builder(
                Component.translatable(LangKeys.done),
                b -> done()
            ).bounds(doneRect.point.x, doneRect.point.y, doneRect.width, doneRect.height).build();
        }
        addRenderableWidget(doneButton);

        lockButton = new LockIconButton(
            getCenterX() - 10,
            doneRect.point.y - 30,
            b -> lockButton.setLocked(!lockButton.isLocked())
        );
        lockButton.setLocked(oldSign.map(SignBlockPart::isLocked).orElse(false));
        addRenderableWidget(lockButton);

        // Rotation field — sits where the wayshrine destination input used to be.
        Rect rotationInputBoxRect = new Rect(
            new Point(getCenterX() - centerGap, getCenterY() - centralAreaHeight / 2 + 4 * inputSignsScale + 30),
            new TextureSize(80, 20),
            Rect.XAlignment.Right, Rect.YAlignment.Center);
        rotationInputField = new AngleInputBox(font, rotationInputBoxRect, 0);
        addRenderableWidget(rotationInputField);
        rotationLabel = new TextDisplay(
            Component.translatable(LangKeys.rotationLabel),
            rotationInputBoxRect.at(Rect.XAlignment.Left, Rect.YAlignment.Center).add(-10, 0),
            Rect.XAlignment.Right, Rect.YAlignment.Center,
            font
        );
        addRenderableOnly(rotationLabel);

        Rect modelRect = new Rect(
            new Point(getCenterX() + centerGap + 3 * inputSignsScale, getCenterY() - centralAreaHeight / 2),
            new TextureSize(22, 16).scale(inputSignsScale),
            Rect.XAlignment.Left,
            Rect.YAlignment.Top);
        GuiModelRenderer postRenderer = new GuiModelRenderer(
            modelRect, postModel,
            0, -0.5f,
            RenderType.solid(),
            new int[]{colorFrom(postTexture.tint())});
        addRenderableOnly(postRenderer);
        Point modelRectTop = modelRect.at(Rect.XAlignment.Center, Rect.YAlignment.Top);

        final int inputBoxesZOffset = 100;
        Rect wideInputRect = new Rect(
            modelRectTop.add(-7 * inputSignsScale, 2 * inputSignsScale),
            modelRectTop.add(11 * inputSignsScale, 6 * inputSignsScale)
        );
        wideSignInputBox = new InputBox(font, wideInputRect, false, inputBoxesZOffset);
        wideSignInputBox.setBordered(false);
        wideSignInputBox.setTextColor(Colors.black);
        widgetsToFlip.add(new FlippableAtPivot(wideSignInputBox, modelRectTop.x));

        wideSignRenderer = new GuiModelRenderer(
            modelRect, wideModel,
            0, 0.24f,
            RenderType.solid(),
            new int[]{colorFrom(mainTexture.tint()), colorFrom(secondaryTexture.tint())});
        widgetsToFlip.add(wideSignRenderer);

        Rect shortInputRect = new Rect(
            modelRectTop.add(3 * inputSignsScale, 2 * inputSignsScale),
            modelRectTop.add(14 * inputSignsScale, 6 * inputSignsScale)
        );
        shortSignInputBox = new InputBox(font, shortInputRect, false, inputBoxesZOffset);
        shortSignInputBox.setBordered(false);
        shortSignInputBox.setTextColor(Colors.black);
        widgetsToFlip.add(new FlippableAtPivot(shortSignInputBox, modelRectTop.x));

        shortSignRenderer = new GuiModelRenderer(
            modelRect, shortModel,
            0, 0.24f,
            RenderType.solid(),
            new int[]{colorFrom(mainTexture.tint()), colorFrom(secondaryTexture.tint())});
        widgetsToFlip.add(shortSignRenderer);

        Rect largeInputRect = new Rect(
            modelRectTop.add(-7 * inputSignsScale, 3 * inputSignsScale),
            modelRectTop.add(9 * inputSignsScale, 14 * inputSignsScale))
            .withHeight(height -> height / 4 - 1);
        InputBox firstLarge = new InputBox(font, largeInputRect, false, inputBoxesZOffset);
        firstLarge.setBordered(false);
        firstLarge.setTextColor(Colors.black);
        largeInputRect = largeInputRect.withPoint(p -> p.withY(Math.round(modelRectTop.y + (13 - 3 * 2.5f) * inputSignsScale)));
        InputBox secondLarge = new InputBox(font, largeInputRect, false, inputBoxesZOffset);
        secondLarge.setBordered(false);
        secondLarge.setTextColor(Colors.black);
        largeInputRect = largeInputRect.withPoint(p -> p.withY(Math.round(modelRectTop.y + (13 - 2 * 2.5f) * inputSignsScale)));
        InputBox thirdLarge = new InputBox(font, largeInputRect, false, inputBoxesZOffset);
        thirdLarge.setBordered(false);
        thirdLarge.setTextColor(Colors.black);
        largeInputRect = largeInputRect.withPoint(p -> p.withY(Math.round(modelRectTop.y + (13 - 1 * 2.5f) * inputSignsScale)));
        InputBox fourthLarge = new InputBox(font, largeInputRect, false, inputBoxesZOffset);
        fourthLarge.setBordered(false);
        fourthLarge.setTextColor(Colors.black);
        firstLarge.addKeyCodeListener(KeyCodes.Down, () -> setInitialFocus(secondLarge));
        secondLarge.addKeyCodeListener(KeyCodes.Up, () -> setInitialFocus(firstLarge));
        secondLarge.addKeyCodeListener(KeyCodes.Down, () -> setInitialFocus(thirdLarge));
        thirdLarge.addKeyCodeListener(KeyCodes.Up, () -> setInitialFocus(secondLarge));
        thirdLarge.addKeyCodeListener(KeyCodes.Down, () -> setInitialFocus(fourthLarge));
        fourthLarge.addKeyCodeListener(KeyCodes.Up, () -> setInitialFocus(thirdLarge));
        widgetsToFlip.add(new FlippableAtPivot(firstLarge, modelRectTop.x));
        widgetsToFlip.add(new FlippableAtPivot(secondLarge, modelRectTop.x));
        widgetsToFlip.add(new FlippableAtPivot(thirdLarge, modelRectTop.x));
        widgetsToFlip.add(new FlippableAtPivot(fourthLarge, modelRectTop.x));

        largeSignRenderer = new GuiModelRenderer(
            modelRect, largeModel,
            0, -0.01f,
            RenderType.solid(),
            new int[]{colorFrom(mainTexture.tint()), colorFrom(secondaryTexture.tint())});
        widgetsToFlip.add(largeSignRenderer);

        largeSignInputBoxes = ImmutableList.of(firstLarge, secondLarge, thirdLarge, fourthLarge);
        allSignInputBoxes = ImmutableList.of(wideSignInputBox, shortSignInputBox, firstLarge, secondLarge, thirdLarge, fourthLarge);

        Button switchDirectionButton = newImageButton(
            TextureResource.flipDirection,
            0,
            new Point(modelRect.point.x, modelRect.max().y + centerGap),
            1,
            Rect.XAlignment.Left, Rect.YAlignment.Top,
            this::flip
        );
        addRenderableWidget(switchDirectionButton);

        colorInputBox = new ColorInputBox(font,
            new Rect(
                new Point(switchDirectionButton.getX() + switchDirectionButton.getWidth() + 20, switchDirectionButton.getY() + switchDirectionButton.getHeight() / 2),
                80, 20,
                Rect.XAlignment.Left, Rect.YAlignment.Center
            ), 0);
        colorInputBox.setColorResponder(color -> allSignInputBoxes.forEach(b -> b.setTextColor(color)));
        addRenderableWidget(colorInputBox);

        overlaySelectionButtons.clear();
        int i = 0;
        for(Overlay overlay: Overlay.getAllOverlays()) {
            FlippableModel overlayModel = FlippableModel.loadFrom(
                PostModelResources.wideOverlayLocation, PostModelResources.wideOverlayFlippedLocation, overlay.textureFor(SmallWideSignBlockPart.class)
            );
            overlaySelectionButtons.add(new ModelButton(
                TextureResource.signTypeSelection, new Point(getCenterX() - centerGap - i * 37, rotationInputBoxRect.max().y + 15),
                overlayButtonsScale, Rect.XAlignment.Right, Rect.YAlignment.Top,
                rect -> rect.withPoint(p -> p.add(Math.round(-4 / typeSelectionButtonsScale * overlayButtonsScale), 0)).scaleCenter(0.75f),
                () -> switchOverlay(Optional.of(overlay)),
                new ModelButton.ModelData(postModel, 0, -0.5f, itemStack, RenderType.solid(), new int[]{colorFrom(postTexture.tint())}),
                new ModelButton.ModelData(wideModel, 0, 0.25f, itemStack, RenderType.solid(), new int[]{colorFrom(mainTexture.tint()), colorFrom(secondaryTexture.tint())}),
                new ModelButton.ModelData(overlayModel, 0, 0.25f, itemStack, RenderType.cutout(), new int[]{colorFrom(overlay.tint)})
            ));
            i++;
        }
        if(i > 0)
            overlaySelectionButtons.add(new ModelButton(
                TextureResource.signTypeSelection, new Point(getCenterX() - centerGap - i * 37, rotationInputBoxRect.max().y + 15),
                overlayButtonsScale, Rect.XAlignment.Right, Rect.YAlignment.Top,
                rect -> rect.withPoint(p -> p.add(Math.round(-4 / typeSelectionButtonsScale * overlayButtonsScale), 0)).scaleCenter(0.75f),
                () -> switchOverlay(Optional.empty()),
                new ModelButton.ModelData(postModel, 0, -0.5f, itemStack, RenderType.solid(), new int[]{colorFrom(postTexture.tint())}),
                new ModelButton.ModelData(wideModel, 0, 0.25f, itemStack, RenderType.solid(), new int[]{colorFrom(mainTexture.tint()), colorFrom(secondaryTexture.tint())})
            ));
        for(Button button : overlaySelectionButtons) addRenderableWidget(button);


        switchTo(currentType);
        switchOverlay(selectedOverlay);
        switch (currentType) {
            case Wide:
                wideSignInputBox.setValue(currentText[0].get());
                break;
            case Short:
                shortSignInputBox.setValue(currentText[0].get());
                break;
            case Large:
                for(i = 0; i < largeSignInputBoxes.size(); i++) {
                    largeSignInputBoxes.get(i).setValue(currentText[i].get());
                }
                break;
        }
        if(isFlipped ^ widgetsToFlip.get(0).isFlipped()) flip();
        colorInputBox.setSelectedColor(currentColor);
        rotationInputField.setSelectedAngle(Angle.fromDegrees(Math.round(currentAngle.degrees())));

        if(!hasBeenInitialized) {
            // Default the rotation to "facing the player" when creating a new sign.
            IDelay.onClientUntil(() -> minecraft() != null && minecraft().player != null, () -> {
                if(!oldSign.isPresent() && rotationInputField.getCurrentAngle().equals(Angle.ZERO)) {
                    Angle playerYaw = Angle.fromDegrees(-minecraft().player.getYRot()).normalized();
                    Angle awayFromPlayer = playerYaw.add(Angle.fromRadians((float) Math.PI)).normalized();
                    IDelay.onClientUntil(
                        () -> widgetsToFlip.size() > 0,
                        () -> rotationInputField.setSelectedAngle((widgetsToFlip.get(0).isFlipped() ? playerYaw : awayFromPlayer)),
                        100,
                        Optional.empty()
                    );
                }
            });
        }

        final int newSignItemSize = 16;
        TextDisplay newSignHint = new TextDisplay(
            Component.translatable(LangKeys.newSignHint),
            new Point(getCenterX() - newSignItemSize, (int) ((doneButton.getY() + doneButton.getHeight() + height) / 2f)),
            Rect.XAlignment.Center, Rect.YAlignment.Center,
            font
        );
        addRenderableOnly(newSignHint);
        GuiItemRenderer ir = new GuiItemRenderer(
            new Rect(newSignHint.rect.at(Rect.XAlignment.Right, Rect.YAlignment.Center), newSignItemSize, newSignItemSize, Rect.XAlignment.Left, Rect.YAlignment.Center),
            itemToDropOnBreak
        );
        addRenderableOnly(ir);
        AtomicReference<Runnable> cycleItem = new AtomicReference<>();
        AtomicInteger cycleItemIndex = new AtomicInteger(0);
        AtomicInteger cycleItemIngredientIndex = new AtomicInteger(0);
        AtomicLong nextCycleAt = new AtomicLong(System.currentTimeMillis());
        cycleItem.set(() -> {
            if(isClosed) return;
            var options = PostBlock.AllVariants.get(cycleItemIndex.get()).type.addSignIngredient.apply(Minecraft.getInstance().level.registryAccess()).getItems();
            ir.setItemStack(options[cycleItemIngredientIndex.get()].copy());
            if(cycleItemIngredientIndex.get() >= options.length - 1) {
                cycleItemIndex.set((cycleItemIndex.get() + 1) % PostBlock.AllVariants.size());
                cycleItemIngredientIndex.set(0);
            } else cycleItemIngredientIndex.incrementAndGet();
            nextCycleAt.set(nextCycleAt.get() + (options.length < 2 ? 1500 : (options.length == 2 ? 1000 : 500)));
            IDelay.onClientUntil(
                () -> System.currentTimeMillis() >= nextCycleAt.get(),
                () -> cycleItem.get().run()
            );
        });
        cycleItem.get().run();

        hasBeenInitialized = true;
        setFocused(currentSignInputBox);
        currentSignInputBox.setFocused(true);
    }

    private void flip() {
        widgetsToFlip.forEach(Flippable::flip);
    }

    private int colorFrom(Optional<Tint> tint) {
        return tint.map(t -> t.getColorAt(minecraft.level, minecraft.player.blockPosition())).orElse(Colors.white);
    }

    // Texture must include highlight below main
    private static SignpostImageButton newImageButton(
        TextureResource texture,
        int index,
        Point referencePoint,
        float scale,
        Rect.XAlignment xAlignment,
        Rect.YAlignment yAlignment,
        Runnable onClick
    ){
        Rect rect = new Rect(referencePoint, texture.size.scale(scale), xAlignment, yAlignment);
        return new SignpostImageButton(
            texture,
            rect,
            b -> onClick.run()
        );
    }

    private int getCenterX() { return this.width / 2; }
    private int getCenterY() { return this.height / 2; }

    private final List<AbstractWidget> selectionDependentWidgets = Lists.newArrayList();

    private void switchTo(SignType type) {
        switch (type) {
            case Wide -> switchToWide();
            case Short -> switchToShort();
            case Large -> switchToLarge();
            default -> throw new RuntimeException("Sign type " + type + " is not supported");
        }
    }

    private void switchToWide(){
        if(selectedType == SignType.Wide) return;
        clearTypeDependentChildren();
        selectedType = SignType.Wide;

        switchSignInputBoxTo(wideSignInputBox);

        addRenderableOnly(wideSignRenderer);
        addTypeDependentChild(wideSignInputBox);
        currentSignRenderer = wideSignRenderer;
        switchOverlay(selectedOverlay);
    }

    private void switchToShort(){
        if(selectedType == SignType.Short) return;
        clearTypeDependentChildren();
        selectedType = SignType.Short;

        switchSignInputBoxTo(shortSignInputBox);

        addRenderableOnly(shortSignRenderer);
        addTypeDependentChild(shortSignInputBox);
        currentSignRenderer = shortSignRenderer;
        switchOverlay(selectedOverlay);
    }

    private void switchToLarge(){
        if(selectedType == SignType.Large) return;
        clearTypeDependentChildren();
        selectedType = SignType.Large;

        switchSignInputBoxTo(largeSignInputBoxes.get(0));

        addRenderableOnly(largeSignRenderer);
        addTypeDependentChildren(largeSignInputBoxes);
        currentSignRenderer = largeSignRenderer;
        switchOverlay(selectedOverlay);
    }

    private GuiModelRenderer currentOverlay;

    private void switchOverlay(Optional<Overlay> overlay) {
        if(currentOverlay != null) {
            ((ScreenAccessor)this).getRenderables().remove(currentOverlay);
            widgetsToFlip.remove(currentOverlay);
        }
        this.selectedOverlay = overlay;
        if(!overlay.isPresent()) return;
        Overlay o = overlay.get();
        switch(selectedType) {
            case Wide:
                currentOverlay = new GuiModelRenderer(
                    wideSignRenderer.rect,
                    FlippableModel.loadFrom(PostModelResources.wideOverlayLocation, PostModelResources.wideOverlayFlippedLocation, o.textureFor(SmallWideSignBlockPart.class)),
                    0, 0.25f,
                    RenderType.cutout(),
                    new int[]{colorFrom(o.tint)});
                break;
            case Short:
                currentOverlay = new GuiModelRenderer(
                    shortSignRenderer.rect,
                    FlippableModel.loadFrom(PostModelResources.shortOverlayLocation, PostModelResources.shortOverlayFlippedLocation, o.textureFor(SmallShortSignBlockPart.class)),
                    0, 0.25f,
                    RenderType.cutout(),
                    new int[]{colorFrom(o.tint)});
                break;
            case Large:
                currentOverlay = new GuiModelRenderer(
                    largeSignRenderer.rect,
                    FlippableModel.loadFrom(PostModelResources.largeOverlayLocation, PostModelResources.largeOverlayFlippedLocation, o.textureFor(LargeSignBlockPart.class)),
                    0, 0,
                    RenderType.cutout(),
                    new int[]{colorFrom(o.tint)});
                break;
        }
        addRenderableOnly(currentOverlay);
        if(currentSignRenderer.isFlipped()) currentOverlay.flip();
        widgetsToFlip.add(currentOverlay);
    }

    private void switchSignInputBoxTo(InputBox box) {
        if(currentSignInputBox != null)
            box.setValue(currentSignInputBox.getValue());
        currentSignInputBox = box;
    }

    private void clearTypeDependentChildren(){
        for(AbstractWidget b : selectionDependentWidgets) removeWidget(b);
        ((ScreenAccessor)this).getRenderables().remove(currentSignRenderer);
        selectionDependentWidgets.clear();
    }

    private void addTypeDependentChildren(Collection<? extends AbstractWidget> widgets){
        selectionDependentWidgets.addAll(widgets);
        for(AbstractWidget w : widgets) addRenderableWidget(w);
    }

    private void addTypeDependentChild(AbstractWidget widget){
        selectionDependentWidgets.add(widget);
        addRenderableWidget(widget);
    }

    private boolean isClosed = false;

    @Override
    public void onClose() {
        super.onClose();
        isClosed = true;
    }

    private void removeSign() {
        if(oldSign.isPresent())
            PacketHandler.getInstance().sendToServer(new PostTile.PartRemovedEvent.Packet(
                oldTilePartInfo.get(), true
            ));
        else Signpost.LOGGER.error("Tried to remove a sign, but the necessary information was missing.");
        minecraft().setScreen(null);
    }

    private void done() {
        apply();
        minecraft().setScreen(null);
        isClosed = true;
    }

    private void apply() {
        PostTile.TilePartInfo tilePartInfo = oldTilePartInfo.orElseGet(() ->
            new PostTile.TilePartInfo(tile.getLevel().dimension().location(), tile.getBlockPos(), UUID.randomUUID()));
        var registries = tile.getLevel().registryAccess();
        CompoundTag data;
        boolean isLocked = lockButton.isLocked();
        var mainTex = oldSign.map(SignBlockPart::getMainTexture).orElse(modelType.mainTexture);
        var secondaryTex = oldSign.map(SignBlockPart::getSecondaryTexture).orElse(modelType.secondaryTexture);
        AngleProvider angle = new AngleProvider.Literal(rotationInputField.getCurrentAngle());
        switch (selectedType) {
            case Wide -> {
                data = SmallWideSignBlockPart.METADATA.encode(
                    new SmallWideSignBlockPart(
                        angle,
                        asNameProvider(wideSignInputBox.getValue()),
                        wideSignRenderer.isFlipped(),
                        mainTex,
                        secondaryTex,
                        selectedOverlay,
                        colorInputBox.getCurrentColor(),
                        itemToDropOnBreak,
                        modelType,
                        isLocked
                    ), registries
                );
                if (oldSign.isPresent()) {
                    PacketHandler.getInstance().sendToServer(new PostTile.PartMutatedEvent.Packet(
                        tilePartInfo, data,
                        SmallWideSignBlockPart.METADATA.identifier,
                        new Vector3(0, localHitPos.y > 0.5f ? 0.75f : 0.25f, 0)
                    ));
                } else {
                    PacketHandler.getInstance().sendToServer(new PostTile.PartAddedEvent.Packet(
                        tilePartInfo, data,
                        SmallWideSignBlockPart.METADATA.identifier,
                        new Vector3(0, localHitPos.y > 0.5f ? 0.75f : 0.25f, 0), itemToDropOnBreak, PlayerHandle.from(minecraft().player)
                    ));
                }
            }
            case Short -> {
                data = SmallShortSignBlockPart.METADATA.encode(
                    new SmallShortSignBlockPart(
                        angle,
                        asNameProvider(shortSignInputBox.getValue()),
                        shortSignRenderer.isFlipped(),
                        mainTex,
                        secondaryTex,
                        selectedOverlay,
                        colorInputBox.getCurrentColor(),
                        itemToDropOnBreak,
                        modelType,
                        isLocked
                    ), registries
                );
                if (oldSign.isPresent()) {
                    PacketHandler.getInstance().sendToServer(new PostTile.PartMutatedEvent.Packet(
                        tilePartInfo, data,
                        SmallShortSignBlockPart.METADATA.identifier,
                        new Vector3(0, localHitPos.y > 0.5f ? 0.75f : 0.25f, 0)
                    ));
                } else {
                    PacketHandler.getInstance().sendToServer(new PostTile.PartAddedEvent.Packet(
                        tilePartInfo, data,
                        SmallShortSignBlockPart.METADATA.identifier,
                        new Vector3(0, localHitPos.y > 0.5f ? 0.75f : 0.25f, 0), itemToDropOnBreak, PlayerHandle.from(minecraft().player)
                    ));
                }
            }
            case Large -> {
                data = LargeSignBlockPart.METADATA.encode(
                    new LargeSignBlockPart(
                        angle,
                        new NameProvider[]{
                            asNameProvider(largeSignInputBoxes.get(0).getValue()),
                            asNameProvider(largeSignInputBoxes.get(1).getValue()),
                            asNameProvider(largeSignInputBoxes.get(2).getValue()),
                            asNameProvider(largeSignInputBoxes.get(3).getValue()),
                        },
                        currentSignRenderer.isFlipped(),
                        mainTex,
                        secondaryTex,
                        selectedOverlay,
                        colorInputBox.getCurrentColor(),
                        itemToDropOnBreak,
                        modelType,
                        isLocked
                    ), registries
                );
                if (oldSign.isPresent()) {
                    PacketHandler.getInstance().sendToServer(new PostTile.PartMutatedEvent.Packet(
                        tilePartInfo, data,
                        LargeSignBlockPart.METADATA.identifier,
                        new Vector3(0, localHitPos.y >= 0.5f ? 0.501f : 0.499f, 0)
                    ));
                } else {
                    PacketHandler.getInstance().sendToServer(new PostTile.PartAddedEvent.Packet(
                        tilePartInfo, data,
                        LargeSignBlockPart.METADATA.identifier,
                        new Vector3(0, 0.5f, 0), itemToDropOnBreak, PlayerHandle.from(minecraft().player)
                    ));
                }
            }
        }
    }

    private NameProvider asNameProvider(String name) {
        return new NameProvider.Literal(name);
    }

}
