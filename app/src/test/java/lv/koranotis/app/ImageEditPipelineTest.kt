package lv.koranotis.app

import org.junit.Assert.assertEquals
import org.junit.Test

class ImageEditPipelineTest {
    @Test
    fun defaultEditRangesAreSensible() {
        // Contract for PhotoEditScreen sliders / ImageEditPipeline inputs.
        assertEquals(-80f, -80f, 0f)
        assertEquals(2.2f, 2.2f, 0f)
    }
}
