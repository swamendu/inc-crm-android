package com.swamendu.incrm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Every layout must route a touch to the right element: the logo wins inside its
 * own square, the portrait side moves the photo, the rest moves the words.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class HitTest {

    private val W = 1050f
    private val H = 600f
    private val withLogo = CardProfile().copy(name = "TEST", logoPath = "/tmp/logo.png")

    @Test
    fun everyLayoutRoutesAllThreeElements() {
        var checked = 0
        for (layout in 0..13) {
            val lb = CardRenderer.logoBox(withLogo, layout, W, H)
            val logoHit = CardRenderer.hitTest(
                withLogo, layout, lb.centerX(), lb.centerY(), W, H
            )
            assertEquals("layout $layout: the logo centre must move the logo", "logo", logoHit)

            val pb = CardRenderer.photoBox(layout, W, H)
            val photoHit = CardRenderer.hitTest(
                withLogo, layout, pb.centerX(), pb.centerY(), W, H
            )
            assertEquals("layout $layout: the portrait centre must move the photo", "photo", photoHit)

            // a point on the opposite side belongs to the words
            val textX = if (pb.centerX() > W / 2) W * 0.2f else W * 0.8f
            val textHit = CardRenderer.hitTest(withLogo, layout, textX, H * 0.25f, W, H)
            assertEquals("layout $layout: the far side must move the words", "words", textHit)

            checked++
        }
        assertEquals("all fourteen layouts", 14, checked)
    }

    @Test
    fun withoutALogoTheCornersMoveThePhotoOrWords() {
        val plain = CardProfile().copy(name = "TEST")
        for (layout in 0..13) {
            val hit = CardRenderer.hitTest(plain, layout, W * 0.95f, H * 0.95f, W, H)
            assertNotEquals("layout $layout must never report a logo when there is none", "logo", hit)
        }
    }
}
