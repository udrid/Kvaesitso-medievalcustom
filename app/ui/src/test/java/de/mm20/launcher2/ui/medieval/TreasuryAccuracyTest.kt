package de.mm20.launcher2.ui.medieval

import de.mm20.launcher2.oraclebridge.Bill
import de.mm20.launcher2.oraclebridge.BillPayment
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** T26 (owner 2026-12-18): a stale bank number must look stale, and bills paid but not yet taken come off "In hand". */
class TreasuryAccuracyTest {
    private val today = LocalDate.of(2026, 12, 18)
    private val now = LocalDateTime.of(2026, 12, 18, 8, 0)
    private fun ms(t: LocalDateTime) = t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private val power = Bill("Power", 120.0, true, "2027-01-24", true, listOf("Example Power"), "2026-12-15", 41.3)
    private val gas = Bill("Gas", 90.0, true, "2027-01-09", true, listOf("Example Gas"), "2026-12-15", 187.65)
    private val phone = Bill("Phone", 50.0, false, "2026-12-20", true, listOf("Example Mobile"))
    private val bills = listOf(power, gas, phone)

    @Test fun paidBillsComeOffUntilTheBankShowsThem() {
        val out = goingOut(bills, emptyList(), emptyList(), today)
        assertEquals(listOf("Power", "Gas"), out.map { it.name })
        assertEquals(228.95, out.sumOf { it.amount }, 0.001)
        // the bank shows the power payment (even a pending one dated a day early): only gas is left
        assertEquals(listOf("Gas"), goingOut(bills, emptyList(), listOf(BankSeen("Power", "2026-12-14")), today).map { it.name })
    }

    @Test fun nothingBeforeTheFirstBankLookNorAfterTenDays() {
        assertEquals(0, goingOut(bills, emptyList(), null, today).size)
        assertEquals(0, goingOut(bills, emptyList(), emptyList(), today.plusDays(11)).size)
        // an old bank payment from last month does not count for this one
        assertEquals(2, goingOut(bills, emptyList(), listOf(BankSeen("Power", "2026-11-16")), today).size)
    }

    @Test fun aMarkUsesTheExactAmountOnlyAndNeverTwice() {
        val marked = listOf(BillPayment("Phone", "2026-12-20", "2026-12-17", "Marked by you"), BillPayment("Gas", "2027-01-09", "2026-12-17", "Marked by you"))
        val out = goingOut(bills, marked, emptyList(), today)
        assertEquals(listOf("Power", "Gas", "Phone"), out.map { it.name })
        assertEquals(187.65, out.first { it.name == "Gas" }.amount, 0.001) // the paid amount, not the estimate
        assertEquals(0, goingOut(listOf(phone), listOf(BillPayment("Phone", "2026-12-20", "2026-12-17", BankHow)), emptyList(), today).size)
        assertEquals(0, goingOut(listOf(phone), listOf(BillPayment("Phone", "2026-12-20", "2026-12-17", "Marked by you", undone = true)), emptyList(), today).size)
    }

    @Test fun bankSeenNamesBillsOnly() {
        val signs = listOf(PaymentSign("EXAMPLE POWER CO WEB PMT", LocalDate.of(2026, 12, 17), BankHow, 41.3), PaymentSign("Coffee", today, BankHow, 4.0))
        assertEquals(listOf(BankSeen("Power", "2026-12-17")), bankSeen(bills, signs))
        // the bank calls the payee something else, but it is the paid amount to the cent: it is taken
        assertEquals(listOf(BankSeen("Gas", "2026-12-16")), bankSeen(bills, listOf(PaymentSign("ACH DEBIT 0042", LocalDate.of(2026, 12, 16), BankHow, 187.65))))
        // the same payee with a very different amount is some other charge
        assertEquals(emptyList<BankSeen>(), bankSeen(bills, listOf(PaymentSign("EXAMPLE POWER CO", LocalDate.of(2026, 12, 17), BankHow, 3.0))))
    }

    private val fresh = TreasuryState(
        connected = true, updated = ms(now.minusHours(1)),
        accounts = listOf(TreasuryAccount("a/1", "Checking", "Example Bank", 1300.0, asOf = ms(now.minusHours(10)))),
    )

    @Test fun theLabelSaysWhenTheBankItselfIsOld() {
        assertEquals("In hand", inHandLabel(fresh, now))
        assertEquals("After bills", inHandLabel(fresh, now, out = 228.95))
        val stale = fresh.copy(accounts = fresh.accounts.map { it.copy(asOf = ms(now.minusDays(2))) })
        assertEquals("Dec 16, after bills", inHandLabel(stale, now, out = 228.95))
        assertEquals("As of Dec 16", inHandLabel(stale, now))
        // a ticked-out account does not make it stale
        val other = fresh.copy(accounts = fresh.accounts + TreasuryAccount("a/2", "Old", "Example Bank", 5.0, counted = false, asOf = ms(now.minusDays(9))))
        assertEquals("In hand", inHandLabel(other, now))
        assertEquals("As of Dec 16", inHandLabel(stale.copy(error = "Example Bank needs you to sign in again"), now))
    }

    @Test fun neverPastSimpleFinsDailyLimit() {
        org.junit.Assert.assertTrue(TreasuryData.callAllowed(19))
        org.junit.Assert.assertFalse(TreasuryData.callAllowed(20))
    }
}
