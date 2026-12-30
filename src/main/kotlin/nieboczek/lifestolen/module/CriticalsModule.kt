package nieboczek.lifestolen.module

import net.minecraft.network.protocol.Packet
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket
import net.minecraft.network.protocol.game.ServerboundPunchPacket
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.player.Player
import nieboczek.lifestolen.config.serializer.base.EnumSerializer

object CriticalsModule : Module("Criticals", Category.COMBAT) {
    val mode by enum("Mode", Mode.PACKET)

    private const val PACKET_Y_OFFSET = 0.0001

    private var clientTick = 0L
    private var positionSinceTickEnd = false
    private var restoreNeeded = false

    private var bypassingAttack = false
    private var pendingManualAttack: Entity? = null
    private var cancelNextPunch = false
    private var lastJumpTick = -1L

    override fun tick() {
        if (restoreNeeded) {
            restoreNeeded = false
            player.connection.send(
                ServerboundMovePlayerPacket.StatusOnly(true, player.horizontalCollision)
            )
        }

        clientTick++
    }

    override fun enable() = reset()

    override fun disable() = reset()

    fun reset() {
        val restoreGround = restoreNeeded
        restoreNeeded = false
        pendingManualAttack = null
        cancelNextPunch = false
        bypassingAttack = false
        lastJumpTick = -1L
        positionSinceTickEnd = false

        if (restoreGround) {
            player.connection.send(
                ServerboundMovePlayerPacket.StatusOnly(true, player.horizontalCollision)
            )
        }
    }

    fun executeAttack(attack: () -> Unit): Boolean {
        if (!allowAttackNow()) return false

        bypassingAttack = true
        try {
            attack()
        } finally {
            bypassingAttack = false
        }
        return true
    }

    fun handleManualAttack(player: Player, entity: Entity): Boolean {
        if (player != mc.player || bypassingAttack || allowAttackNow()) return true

        pendingManualAttack = entity
        // Minecraft sends a punch packet in attack(), which would reset attack strength.
        cancelNextPunch = true
        return false
    }

    fun processPendingAttack() {
        val target = pendingManualAttack ?: return
        if (isDisabled()) {
            pendingManualAttack = null
            return
        }
        if (target.isRemoved || !target.isAlive) {
            pendingManualAttack = null
            return
        }
        if (!allowAttackNow()) return

        pendingManualAttack = null
        val gameMode = mc.gameMode ?: return
        val player = mc.player ?: return

        bypassingAttack = true
        try {
            gameMode.attack(player, target)
            player.connection.send(ServerboundPunchPacket.INSTANCE)
        } finally {
            bypassingAttack = false
        }
    }

    fun shouldCancelPacket(packet: Packet<*>): Boolean {
        if (packet is ServerboundPunchPacket && cancelNextPunch) {
            cancelNextPunch = false
            return true
        }

        return false
    }

    fun handleOutgoingPacket(packet: Packet<*>) {
        when (packet) {
            is ServerboundClientTickEndPacket -> positionSinceTickEnd = false
            is ServerboundMovePlayerPacket.Pos,
            is ServerboundMovePlayerPacket.PosRot -> {
                if (positionSinceTickEnd) {
                    // Minecraft disconnects when we send two movement packets in one tick
                    player.connection.send(ServerboundClientTickEndPacket.INSTANCE)
                }
                positionSinceTickEnd = true
            }
        }
    }

    private fun allowAttackNow(): Boolean {
        if (isDisabled()) return true

        return when (mode) {
            Mode.PACKET -> allowPacketAttack()
            Mode.JUMP -> allowJumpAttack()
        }
    }

    private fun allowPacketAttack(): Boolean {
        if (canCriticalNow() || hasBlockingCriticalState()) return true

        val pos = player.position()
        val collision = player.horizontalCollision

        player.connection.send(
            ServerboundMovePlayerPacket.StatusOnly(false, collision)
        )
        player.connection.send(
            ServerboundMovePlayerPacket.Pos(
                pos.x, pos.y + PACKET_Y_OFFSET, pos.z, false, collision
            )
        )
        player.connection.send(
            ServerboundMovePlayerPacket.Pos(
                pos.x, pos.y, pos.z, false, collision
            )
        )

        restoreNeeded = true
        return true
    }

    private fun allowJumpAttack(): Boolean {
        if (canCriticalNow()) return true
        if (hasBlockingCriticalState()) return true

        if (player.onGround()) {
            if (lastJumpTick != clientTick) {
                lastJumpTick = clientTick
                player.jumpFromGround()
            }
            return false
        }

        return false
    }

    private fun canCriticalNow(): Boolean {
        val player = player
        return player.fallDistance > 0f &&
            !player.onGround() &&
            !player.onClimbable() &&
            !player.isInWater &&
            !player.isMobilityRestricted &&
            !player.isPassenger &&
            !player.isSprinting
    }

    private fun hasBlockingCriticalState(): Boolean {
        val player = player
        return player.isSprinting ||
            player.isInWater ||
            player.onClimbable() ||
            player.isMobilityRestricted ||
            player.isPassenger ||
            player.abilities.flying
    }

    enum class Mode(override val string: String) : EnumSerializer.Serializable<Mode> {
        PACKET("Packet"), JUMP("Jump");

        override fun getMembers() = entries
    }
}
