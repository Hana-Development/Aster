package org.hanayori.aster.dialog;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.dialog.DialogResponseView;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.SingleOptionDialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.entity.Player;
import org.hanayori.aster.dialog.line.DialogLine;
import org.hanayori.aster.util.text.TextUtil;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public final class DialogBuilder {

    private static final ClickCallback.Options REUSABLE = ClickCallback.Options.builder()
        .uses(ClickCallback.UNLIMITED_USES)
        .build();

    private final String title;
    private String externalTitle;
    private boolean canCloseWithEscape = true;
    private DialogBase.DialogAfterAction afterAction = DialogBase.DialogAfterAction.CLOSE;
    private int columns = 2;
    private final List<DialogBody> body = new ArrayList<>();
    private final List<DialogInput> inputs = new ArrayList<>();
    private final List<ActionButton> buttons = new ArrayList<>();

    private DialogBuilder(String title) {
        this.title = title;
    }

    /**
     * @param title MiniMessage title
     */
    public static DialogBuilder of(@NotNull String title) {
        return new DialogBuilder(title);
    }

    /**
     * The title shown on buttons that open this dialog, e.g. in the pause menu.
     */
    public DialogBuilder externalTitle(@NotNull String title) {
        this.externalTitle = title;
        return this;
    }

    public DialogBuilder canCloseWithEscape(boolean canClose) {
        this.canCloseWithEscape = canClose;
        return this;
    }

    /**
     * What happens after a button is clicked; closes the dialog by default.
     */
    public DialogBuilder afterAction(@NotNull DialogBase.DialogAfterAction action) {
        this.afterAction = action;
        return this;
    }

    /**
     * Button columns when there are more than two buttons; 2 by default.
     */
    public DialogBuilder columns(int columns) {
        this.columns = columns;
        return this;
    }

    /**
     * Adds a paragraph of MiniMessage text, one entry per line.
     */
    public DialogBuilder line(@NotNull String... lines) {
        return this.line(DialogLine.of(lines));
    }

    /**
     * Adds a paragraph, clickable if it has an {@link DialogLine#onClick(Consumer) onClick} action.
     */
    public DialogBuilder line(@NotNull DialogLine line) {
        Component text = TextUtil.colorize(TextUtil.joinLines(line.lines().toArray(String[]::new)));
        Consumer<Player> onClick = line.onClick();
        if (onClick != null) {
            text = text.clickEvent(ClickEvent.callback(audience -> {
                if (audience instanceof Player player) {
                    onClick.accept(player);
                }
            }, REUSABLE));
        }
        this.body.add(DialogBody.plainMessage(text));
        return this;
    }

    /**
     * Adds a text field; read it with {@code response.getText(key)}.
     */
    public DialogBuilder text(@NotNull String key, @NotNull String label) {
        return this.input(DialogInput.text(key, TextUtil.colorize(label)).build());
    }

    /**
     * Adds a checkbox; read it with {@code response.getBoolean(key)}.
     */
    public DialogBuilder bool(@NotNull String key, @NotNull String label, boolean initial) {
        return this.input(DialogInput.bool(key, TextUtil.colorize(label)).initial(initial).build());
    }

    /**
     * Adds a slider; read it with {@code response.getFloat(key)}.
     */
    public DialogBuilder range(@NotNull String key, @NotNull String label, float min, float max) {
        return this.input(DialogInput.numberRange(key, TextUtil.colorize(label), min, max).build());
    }

    /**
     * Adds a choice between MiniMessage {@code options}, the first selected. {@code response.getText(key)} returns the
     * chosen option as plain text.
     */
    public DialogBuilder options(@NotNull String key, @NotNull String label, @NotNull String... options) {
        List<SingleOptionDialogInput.OptionEntry> entries = new ArrayList<>();
        for (int i = 0; i < options.length; i++) {
            Component display = TextUtil.colorize(options[i]);
            entries.add(SingleOptionDialogInput.OptionEntry.create(TextUtil.toPlainText(display), display, i == 0));
        }
        return this.input(DialogInput.singleOption(key, TextUtil.colorize(label), entries).build());
    }

    /**
     * Adds any Paper {@link DialogInput}.
     */
    public DialogBuilder input(@NotNull DialogInput input) {
        this.inputs.add(input);
        return this;
    }

    /**
     * Adds a button that only closes the dialog.
     */
    public DialogBuilder button(@NotNull String label) {
        return this.button(ActionButton.builder(TextUtil.colorize(label)).build());
    }

    public DialogBuilder button(@NotNull String label, @NotNull Consumer<Player> onClick) {
        return this.button(label, (player, response) -> onClick.accept(player));
    }

    /**
     * Adds a button whose action can read the dialog's inputs from the response.
     */
    public DialogBuilder button(@NotNull String label, @NotNull BiConsumer<Player, DialogResponseView> onClick) {
        DialogAction action = DialogAction.customClick((response, audience) -> {
            if (audience instanceof Player player) {
                onClick.accept(player, response);
            }
        }, REUSABLE);
        return this.button(ActionButton.builder(TextUtil.colorize(label)).action(action).build());
    }

    /**
     * Adds any Paper {@link ActionButton}.
     */
    public DialogBuilder button(@NotNull ActionButton button) {
        this.buttons.add(button);
        return this;
    }

    /**
     * The layout follows the buttons: none or one is a notice, two a confirmation (first is yes), more a grid.
     */
    public Dialog build() {
        DialogBase.Builder base = DialogBase.builder(TextUtil.colorize(this.title))
            .canCloseWithEscape(this.canCloseWithEscape)
            .afterAction(this.afterAction)
            .body(List.copyOf(this.body))
            .inputs(List.copyOf(this.inputs));
        if (this.externalTitle != null) {
            base.externalTitle(TextUtil.colorize(this.externalTitle));
        }

        DialogType type = switch (this.buttons.size()) {
            case 0 -> DialogType.notice();
            case 1 -> DialogType.notice(this.buttons.getFirst());
            case 2 -> DialogType.confirmation(this.buttons.get(0), this.buttons.get(1));
            default -> DialogType.multiAction(List.copyOf(this.buttons)).columns(this.columns).build();
        };

        DialogBase dialogBase = base.build();
        return Dialog.create(factory -> factory.empty().base(dialogBase).type(type));
    }

    public void open(@NotNull Player player) {
        player.showDialog(this.build());
    }
}
