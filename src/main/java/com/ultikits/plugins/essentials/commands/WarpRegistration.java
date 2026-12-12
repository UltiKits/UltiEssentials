package com.ultikits.plugins.essentials.commands;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.ultikits.plugins.essentials.utils.MessageText;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.Component;
import com.ultikits.ultitools.annotations.command.CmdExecutor;
import com.ultikits.ultitools.command.BrigadierCommand;
import com.ultikits.ultitools.manager.CommandExecutionManager;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.CustomArgumentType;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;

/** Supply quoted replacements directly to Brigadier. The default completion bridge
 * filters them against the literal input a second time, dropping bare prefixes. */
abstract class WarpRegistration implements BrigadierCommand {
    @Component
    public static final class TeleportWarp extends WarpRegistration {
        @Autowired
        public TeleportWarp(WarpCommand executor) {
            super(executor);
        }
    }

    @Component
    public static final class DeleteWarp extends WarpRegistration {
        @Autowired
        public DeleteWarp(DelWarpCommand executor) {
            super(executor);
        }
    }

    private final BaseEssentialsCommand executor;
    private final CmdExecutor spec;

    WarpRegistration(BaseEssentialsCommand executor) {
        this.executor = executor;
        spec = executor.getClass().getAnnotation(CmdExecutor.class);
    }

    @Override
    public List<String> aliases() {
        return List.of(spec.alias()).subList(1, spec.alias().length);
    }

    @Override
    public String description() {
        return MessageText.fallback(executor.messages, spec.description());
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> node() {
        String label = spec.alias()[0];
        return Commands.literal(label)
                .requires(source -> source.getSender() instanceof Player player && player.hasPermission(spec.permission()))
                .executes(ctx -> dispatch(ctx, null))
                .then(Commands.literal(executor.helpCommand()).executes(ctx -> dispatch(ctx, null)))
                .then(Commands.argument("name", new WarpName())
                        .suggests((ctx, builder) -> {
                            if (ctx.getSource().getSender() instanceof Player player) {
                                executor.suggestions(player, label, new String[]{builder.getRemaining()})
                                        .forEach(builder::suggest);
                            }
                            return builder.buildFuture();
                        })
                        .executes(ctx -> dispatch(ctx, StringArgumentType.getString(ctx, "name"))))
                .build();
    }

    private int dispatch(CommandContext<CommandSourceStack> ctx, String name) {
        var sender = ctx.getSource().getSender();
        String label = spec.alias()[0];
        String[] input = ctx.getInput().split("\\s+", 2);
        if (CommandExecutionManager.isPanelDispatch()
                && (CommandExecutionManager.refusePanelCommand(sender, Bukkit.getServer().getCommandMap().getCommand(label),
                        label + (input.length == 2 ? " " + input[1] : ""))
                || CommandExecutionManager.refusePanelCommand(sender, ctx.getInput()))) {
            return 1;
        }
        var context = com.ultikits.ultitools.abstracts.command.CommandContext.builder()
                .sender(sender).commandName(label).alias(input[0])
                .rawArgs(input.length == 2 ? input[1].split("\\s+", -1) : new String[0])
                .executorClass(executor.getClass()).executor(executor).build();
        if (name == null) {
            executor.handleGatedHelp(context);
        } else {
            executor.invokeTyped(context.withMatchedMethod(executor.getMappings().get("<name>"), "<name>")
                    .withParsedParams(Map.of("name", name)));
        }
        return 1;
    }

    // Keep the same token syntax as /setwarp, including unquoted Unicode and punctuation.
    private static final class WarpName implements CustomArgumentType<String, String> {
        @Override
        public String parse(StringReader reader) throws CommandSyntaxException {
            if (reader.canRead() && reader.peek() == '"') {
                return reader.readQuotedString();
            }
            int start = reader.getCursor();
            while (reader.canRead() && !Character.isWhitespace(reader.peek())) {
                reader.skip();
            }
            if (start == reader.getCursor()) {
                throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.readerExpectedSymbol().createWithContext(reader, "name");
            }
            return reader.getString().substring(start, reader.getCursor());
        }

        @Override
        public ArgumentType<String> getNativeType() {
            return StringArgumentType.string();
        }
    }
}
