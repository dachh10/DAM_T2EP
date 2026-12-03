package com.example.dam_t2ep.ui.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The pure navigation helpers of the eight-step wizard.
 *
 * These are supporting facts for the blocking conditions rather than a business
 * rule themselves: they prove the stored `1..8` index resolves to a step, that the
 * ends of the flow have no neighbour, and that the summary's progress label reads
 * exactly as the artboards print it.
 */
class DeliveryWizardStepTest {

    @Test
    fun `the first stored index resolves to package data`() {
        assertEquals(DeliveryWizardStep.PACKAGE_DATA, DeliveryWizardStep.fromIndex(1))
    }

    @Test
    fun `an out of range index resolves to the first step`() {
        assertEquals(DeliveryWizardStep.first(), DeliveryWizardStep.fromIndex(99))
    }

    @Test
    fun `there is no step after the summary`() {
        assertNull(DeliveryWizardStep.after(DeliveryWizardStep.SUMMARY))
    }

    @Test
    fun `there is no step before package data`() {
        assertNull(DeliveryWizardStep.before(DeliveryWizardStep.PACKAGE_DATA))
    }

    @Test
    fun `the wizard has eight steps`() {
        assertEquals(8, DeliveryWizardStep.COUNT)
    }

    @Test
    fun `the first step reports twelve and a half percent`() {
        assertEquals("12.5%", DeliveryWizardStep.progressLabel(DeliveryWizardStep.PACKAGE_DATA))
    }

    @Test
    fun `the last step reports one hundred percent`() {
        assertEquals("100%", DeliveryWizardStep.progressLabel(DeliveryWizardStep.SUMMARY))
    }
}
