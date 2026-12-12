package nieboczek.lifestolen.module

object FakeLagModule : Module("Fake Lag", Category.MOVEMENT) {
    val delay by intRange("Delay", 100..200, 0..500, "ms")
    val recoilTime by int("Recoil Time", 150, 0..500, "ms")
}
