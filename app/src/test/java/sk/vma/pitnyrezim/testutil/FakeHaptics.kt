package sk.vma.pitnyrezim.testutil

import sk.vma.pitnyrezim.haptics.Haptics

/** Haptika pre testy: iba počíta, koľkokrát appka zavibrovala. */
class FakeHaptics : Haptics {
    @Volatile
    var goalReachedCount: Int = 0
        private set

    override fun goalReached() {
        goalReachedCount++
    }
}
