package com.ultikits.plugins.essentials.commands;

import com.ultikits.ultitools.annotations.command.CmdExecutor;
import com.ultikits.ultitools.annotations.command.CmdMapping;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Arrays;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class OtherPlayerPermissionTest {
    @ParameterizedTest(name = "{0}: self keeps the class gate and other adds its own")
    @MethodSource("selfOtherCommands")
    void otherPlayerMappingsRequireADistinctPermission(Class<?> type, String selfMethod, String otherMethod,
                                                       String basePermission, String otherPermission) {
        assertThat(type.getAnnotation(CmdExecutor.class).permission()).isEqualTo(basePermission);
        assertThat(mapping(type, selfMethod).permission()).isEmpty();
        assertThat(mapping(type, otherMethod).permission()).isNotBlank().isEqualTo(otherPermission)
                .isNotEqualTo(basePermission);
    }

    private static Stream<Arguments> selfOtherCommands() {
        return Stream.of(
                Arguments.of(FlyCommand.class, "toggleFly", "toggleFlyOtherByName", "ultiessentials.fly", "ultiessentials.fly.other"),
                Arguments.of(HealCommand.class, "healSelf", "healOtherByName", "ultiessentials.heal.self", "ultiessentials.heal.other"),
                Arguments.of(FeedCommand.class, "feedSelf", "feedOtherByName", "ultiessentials.heal.self", "ultiessentials.heal.other"),
                Arguments.of(GameModeCommand.class, "setGameMode", "setGameModeOtherByName", "ultiessentials.gamemode.self", "ultiessentials.gamemode.other"));
    }

    private static CmdMapping mapping(Class<?> type, String name) {
        return Arrays.stream(type.getDeclaredMethods())
                .filter(method -> method.getName().equals(name) && method.isAnnotationPresent(CmdMapping.class))
                .findFirst().orElseThrow(() -> new AssertionError("Missing @CmdMapping on " + type.getName() + "." + name))
                .getAnnotation(CmdMapping.class);
    }
}
