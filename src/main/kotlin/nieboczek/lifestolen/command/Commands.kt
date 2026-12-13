package nieboczek.lifestolen.command

import com.mojang.blaze3d.platform.InputConstants
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.ChatType
import net.minecraft.network.chat.FormattedText
import net.minecraft.network.chat.Style
import nieboczek.lifestolen.Lifestolen
import nieboczek.lifestolen.gui.notification.Notifications
import nieboczek.lifestolen.gui.widget.ScreenState
import nieboczek.lifestolen.module.util.Renderer2d

object Commands {
    private val colorStyle = Style.EMPTY.withColor(0xBBAAE0)
    private val greenStyle = Style.EMPTY.withColor(0x00FF00)
    private val redStyle = Style.EMPTY.withColor(0xFF6060)
    private val mc = Minecraft.getInstance()

    // Populated by Command.register
    val commands = mutableListOf<Command>()

    // Used for reply command
    var lastSender: String? = null

    fun init() {
        ClientReceiveMessageEvents.CHAT.register { _, _, sender, bound, _ ->
            if (bound.chatType.`is`(ChatType.MSG_COMMAND_INCOMING)) {
                if (sender == null) {
                    Notifications.add(FormattedText.of("/msg sender was not set correctly, was null"))
                    return@register
                }
                lastSender = sender.name()
            }
        }

        Command("friends").subcommand(
            Command("add").argument(Argument("player", Argument.Type.STRING)).executes {
                val name = it.getString("player")
                Lifestolen.cfg.friends.add(name)
                Notifications.add(
                    FormattedText.composite(
                        FormattedText.of("Added "), FormattedText.of(name, colorStyle), FormattedText.of(" to friends"),
                    )
                )
            }).subcommand(
            Command("remove").argument(Argument("player", Argument.Type.FRIENDS)).executes {
                val name = it.getString("player")
                if (Lifestolen.cfg.friends.remove(name)) {
                    Notifications.add(
                        FormattedText.composite(
                            FormattedText.of("Removed "),
                            FormattedText.of(name, colorStyle),
                            FormattedText.of(" from friends"),
                        )
                    )
                } else {
                    Notifications.add(
                        FormattedText.composite(
                            FormattedText.of(name, colorStyle), FormattedText.of(" isn't a friend")
                        )
                    )
                }
            }).subcommand(
            Command("list").executes {
                if (Lifestolen.cfg.friends.isEmpty()) {
                    Notifications.add(FormattedText.of("You have no friends :("))
                    return@executes
                }

                val parts = mutableListOf(FormattedText.of("Friends: "))

                for (friend in Lifestolen.cfg.friends) {
                    parts.add(FormattedText.of(friend, colorStyle))
                    parts.add(FormattedText.of(", "))
                }

                parts.removeLast() // remove last comma
                Notifications.add(FormattedText.composite(parts))
            }).register()

        Command("kys").executes {
            Lifestolen.toggleKillSwitch()
        }.register()

        Command("r").argument(Argument("message", Argument.Type.GREEDY_STRING)).executes {
            if (lastSender != null) {
                val message = it.getString("message")
                val connection = mc.player!!.connection
                val command =
                    if (connection.commands.findNode(listOf("minecraft:msg")) != null) "minecraft:msg" else "msg"

                connection.sendCommand("$command $lastSender $message")
            } else {
                throw CommandError("No one to reply to")
            }
        }.register()

        Command("t").argument(Argument("module", Argument.Type.MODULE)).executes {
            val module = it.getModule("module")
            module.toggle()
            Notifications.addModuleToggleNotification(module)
        }.register()

        Command("cfg").argument(Argument("key", Argument.Type.CONFIG_KEY))
            .argument(Argument("value", Argument.Type.STRING)).executes {
                val key = it.getString("key")
                val value = it.getString("value")

                when (key.lowercase()) {
                    "renderclientbrandtext" -> {
                        val bl = value.toBoolean()
                        Lifestolen.cfg.renderClientBrandText = bl

                        Notifications.add(
                            FormattedText.composite(
                                FormattedText.of("Set "),
                                FormattedText.of("RenderClientBrandText", colorStyle),
                                FormattedText.of(" to "),
                                formattedBoolean(bl, "true", "false"),
                            )
                        )
                    }

                    "commandprefix" -> {
                        Lifestolen.cfg.commandPrefix = value

                        Notifications.add(
                            FormattedText.composite(
                                FormattedText.of("Set "),
                                FormattedText.of("CommandPrefix", colorStyle),
                                FormattedText.of(" to "),
                                FormattedText.of(value, colorStyle),
                            )
                        )
                    }

                    "transforminput" -> {
                        val bl = value.toBoolean()
                        Lifestolen.cfg.transformInput = bl

                        Notifications.add(
                            FormattedText.composite(
                                FormattedText.of("Set "),
                                FormattedText.of("TransformInput", colorStyle),
                                FormattedText.of(" to "),
                                formattedBoolean(bl, "true", "false"),
                            )
                        )
                    }

                    else -> throw CommandError("Unknown config key: $key")
                }
            }.register()

        Command("bind").argument(Argument("module", Argument.Type.MODULE))
            .argument(Argument("key", Argument.Type.STRING)).executes {
                val module = it.getModule("module")
                val keycode = parseKeycode(it.getString("key"))
                module.setBind(keycode)

                val label =
                    if (keycode == 0) "None" else InputConstants.Type.KEYBOARD.getOrCreate(keycode).displayName.string

                Notifications.add(
                    FormattedText.composite(
                        FormattedText.of("Bound "),
                        FormattedText.of(module.name, colorStyle),
                        FormattedText.of(" to "),
                        FormattedText.of(label, colorStyle)
                    )
                )
            }.register()

        Command("debug").argument(Argument("mode", Argument.Type.DEBUG_MODE)).executes {
            val mode = it.getString("mode")
            if (mode == "ui") ScreenState.debug = !ScreenState.debug
            else if (mode == "screen") Renderer2d.debugScreen = !Renderer2d.debugScreen
        }.register()
    }

    fun formattedBoolean(
        bl: Boolean, enabledText: String = "enabled", disabledText: String = "disabled"
    ): FormattedText = if (bl) FormattedText.of(enabledText, greenStyle) else FormattedText.of(disabledText, redStyle)

    private fun parseKeycode(label: String) = when (val lowerCaseLabel = label.lowercase()) {
        "space" -> InputConstants.KEY_SPACE
        "shift", "lshift" -> InputConstants.KEY_LSHIFT
        "rshift" -> InputConstants.KEY_RSHIFT
        "ctrl", "lctrl" -> InputConstants.KEY_LCONTROL
        "rctrl" -> InputConstants.KEY_RCONTROL
        "alt", "lalt" -> InputConstants.KEY_LALT
        "ralt" -> InputConstants.KEY_RALT
        "enter", "return" -> InputConstants.KEY_RETURN
        "tab" -> InputConstants.KEY_TAB
        "backspace" -> InputConstants.KEY_BACKSPACE
        "del", "delete" -> InputConstants.KEY_DELETE
        "ins", "insert" -> InputConstants.KEY_INSERT
        "home" -> InputConstants.KEY_HOME
        "end" -> InputConstants.KEY_END
        "pgup", "pageup" -> InputConstants.KEY_PAGEUP
        "pgdn", "pagedn", "pagedown" -> InputConstants.KEY_PAGEDOWN
        "up" -> InputConstants.KEY_UP
        "down" -> InputConstants.KEY_DOWN
        "left" -> InputConstants.KEY_LEFT
        "right" -> InputConstants.KEY_RIGHT
        "esc", "escape" -> InputConstants.KEY_ESCAPE
        "caps", "capslock" -> InputConstants.KEY_CAPSLOCK
        "pause" -> InputConstants.KEY_PAUSE
        "scrlk", "scrolllock" -> InputConstants.KEY_SCROLLLOCK
        ";" -> InputConstants.KEY_SEMICOLON
        "'" -> InputConstants.KEY_APOSTROPHE
        "\\" -> InputConstants.KEY_BACKSLASH
        "/" -> InputConstants.KEY_SLASH
        "[" -> InputConstants.KEY_LBRACKET
        "]" -> InputConstants.KEY_RBRACKET
        "," -> InputConstants.KEY_COMMA
        "." -> InputConstants.KEY_PERIOD
        "-" -> InputConstants.KEY_MINUS
        "=" -> InputConstants.KEY_EQUALS
        "`" -> InputConstants.KEY_GRAVE
        "f1" -> InputConstants.KEY_F1
        "f2" -> InputConstants.KEY_F2
        "f3" -> InputConstants.KEY_F3
        "f4" -> InputConstants.KEY_F4
        "f5" -> InputConstants.KEY_F5
        "f6" -> InputConstants.KEY_F6
        "f7" -> InputConstants.KEY_F7
        "f8" -> InputConstants.KEY_F8
        "f9" -> InputConstants.KEY_F9
        "f10" -> InputConstants.KEY_F10
        "f11" -> InputConstants.KEY_F11
        "f12" -> InputConstants.KEY_F12
        "f13" -> InputConstants.KEY_F13
        "f14" -> InputConstants.KEY_F14
        "f15" -> InputConstants.KEY_F15
        "f16" -> InputConstants.KEY_F16
        "f17" -> InputConstants.KEY_F17
        "f18" -> InputConstants.KEY_F18
        "f19" -> InputConstants.KEY_F19
        "f20" -> InputConstants.KEY_F20
        "f21" -> InputConstants.KEY_F21
        "f22" -> InputConstants.KEY_F22
        "f23" -> InputConstants.KEY_F23
        "f24" -> InputConstants.KEY_F24
        "a" -> InputConstants.KEY_A
        "b" -> InputConstants.KEY_B
        "c" -> InputConstants.KEY_C
        "d" -> InputConstants.KEY_D
        "e" -> InputConstants.KEY_E
        "f" -> InputConstants.KEY_F
        "g" -> InputConstants.KEY_G
        "h" -> InputConstants.KEY_H
        "i" -> InputConstants.KEY_I
        "j" -> InputConstants.KEY_J
        "k" -> InputConstants.KEY_K
        "l" -> InputConstants.KEY_L
        "m" -> InputConstants.KEY_M
        "n" -> InputConstants.KEY_N
        "o" -> InputConstants.KEY_O
        "p" -> InputConstants.KEY_P
        "q" -> InputConstants.KEY_Q
        "r" -> InputConstants.KEY_R
        "s" -> InputConstants.KEY_S
        "t" -> InputConstants.KEY_T
        "u" -> InputConstants.KEY_U
        "v" -> InputConstants.KEY_V
        "w" -> InputConstants.KEY_W
        "x" -> InputConstants.KEY_X
        "y" -> InputConstants.KEY_Y
        "z" -> InputConstants.KEY_Z
        "0" -> InputConstants.KEY_0
        "1" -> InputConstants.KEY_1
        "2" -> InputConstants.KEY_2
        "3" -> InputConstants.KEY_3
        "4" -> InputConstants.KEY_4
        "5" -> InputConstants.KEY_5
        "6" -> InputConstants.KEY_6
        "7" -> InputConstants.KEY_7
        "8" -> InputConstants.KEY_8
        "9" -> InputConstants.KEY_9
        else -> {
            try {
                val stripped = lowerCaseLabel.removePrefix("key")
                if (stripped != lowerCaseLabel) stripped.toInt() else 0
            } catch (_: NumberFormatException) {
                0
            }
        }
    }
}
