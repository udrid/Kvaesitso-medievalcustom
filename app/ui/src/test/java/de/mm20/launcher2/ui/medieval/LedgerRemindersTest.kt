package de.mm20.launcher2.ui.medieval

import de.mm20.launcher2.oraclebridge.Bill
import de.mm20.launcher2.oraclebridge.BillPayment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** T26 (owner 2026-12-18): the ledger kept showing a calendar reminder to pay a bill that was already paid. */
class LedgerRemindersTest {
    private val today = LocalDate.of(2026, 12, 18)
    private val power = Bill("Power", 120.0, true, "2027-01-24", true, listOf("Example Power", "EXP"), "2026-12-15", 41.3)
    private val water = Bill("Water", 60.0, true, "2026-12-19", true, listOf("Example Water"))
    private val bills = listOf(power, water)

    @Test fun aPaidBillsReminderIsDone() =
        assertTrue(reminderPaid(bills, emptyList(), "Pay EXP (\$41.30, due Dec 24)", today, today))

    @Test fun anUnpaidBillsReminderStays() =
        assertFalse(reminderPaid(bills, emptyList(), "Pay Example Water bill", today, today))

    @Test fun aMarkCountsAndAnUndoneOneDoesNot() {
        assertTrue(reminderPaid(bills, listOf(BillPayment("Water", "2026-12-19", "2026-12-17", "Marked by you")), "Example Water bill due", today, today))
        assertFalse(reminderPaid(bills, listOf(BillPayment("Water", "2026-12-19", "2026-12-17", "Marked by you", undone = true)), "Example Water bill due", today, today))
    }

    @Test fun lastMonthsPaymentDoesNotCloseNextMonthsReminder() =
        assertFalse(reminderPaid(bills, emptyList(), "Pay Example Power", LocalDate.of(2027, 1, 24), LocalDate.of(2027, 1, 20)))

    @Test fun aBillPaidLateDoesNotHideNextMonthsReminder() =
        assertFalse(reminderPaid(bills, listOf(BillPayment("Water", "2026-12-05", "2026-12-20", "Marked by you")), "Pay Example Water", LocalDate.of(2027, 1, 5), LocalDate.of(2027, 1, 3)))

    @Test fun aBillsPlainNameAloneIsNotEnough() =
        assertNull(billOfReminder(listOf(Bill("Rent", 900.0, false, "2027-01-01", true, listOf("Example Homes"))), "Rent a car, due back Friday"))

    @Test fun anEntryThatOnlyNamesTheCompanyIsNotAReminder() {
        assertNull(billOfReminder(bills, "Call Example Power about the outage"))
        assertEquals(power, billOfReminder(bills, "Example Power autopay"))
    }
}
