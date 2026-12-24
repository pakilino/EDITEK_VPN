package com.editek.vpn.engine

import org.junit.Assert.assertThrows
import org.junit.Test

class WireGuardControllerTest {

    @Test
    fun rejectsBlankConfiguration() {
        assertThrows(IllegalArgumentException::class.java) {
            WireGuardController.parseAndValidate(" \n\t")
        }
    }

    @Test
    fun rejectsMalformedConfiguration() {
        assertThrows(Exception::class.java) {
            WireGuardController.parseAndValidate("this is not a WireGuard configuration")
        }
    }
}
