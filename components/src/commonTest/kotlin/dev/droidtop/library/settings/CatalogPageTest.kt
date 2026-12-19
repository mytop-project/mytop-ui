package dev.droidtop.library.settings

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The page's header and button bar, and the model's own rules (docs/SPEC.md 7k, "Page anatomy"). */
class CatalogPageTest {
    private fun button(id: String, role: ButtonRole = ButtonRole.SECONDARY, enabled: Boolean = true, reason: String? = null) =
        PageButton(id = id, label = id, role = role, enabled = enabled, disabledReason = reason, run = {})

    @Test
    fun `a page with a header and a bar leads with both in a group of their own`() {
        val page = CatalogPage(
            header = PageHeader("Title"),
            buttons = listOf(button("a")),
            groups = listOf(CatalogGroup("g", "G", listOf(ActionItem("x", "x")))),
        )
        val groups = page.asGroups()
        assertEquals(listOf(CatalogPage.TOP_GROUP_ID, "g"), groups.map { it.id })
        assertEquals(listOf(PageHeaderItem.ID, ButtonBarItem.ID), groups.first().items.map { it.id })
    }

    @Test
    fun `a page with neither header nor buttons is just its groups`() {
        val page = CatalogPage(groups = listOf(CatalogGroup("g", null, emptyList())))
        assertEquals(listOf("g"), page.asGroups().map { it.id })
    }

    @Test
    fun `a disabled button says why, and the cursor starts on the primary button that can act`() {
        assertEquals("Needs RetroArch", button("b", enabled = false, reason = "Needs RetroArch").shownLabel)
        val bar = ButtonBarItem(listOf(button("a"), button("p", ButtonRole.PRIMARY), button("c")))
        assertEquals(1, bar.initialSlot())
        assertEquals(listOf("a", "p", "c"), bar.slots.map { it?.id })
    }

    @Test
    fun `a bar holds three buttons, one primary, and a danger button always confirms`() {
        assertFailsWith<IllegalArgumentException> { ButtonBarItem(List(4) { button("b$it") }) }
        assertFailsWith<IllegalArgumentException> {
            ButtonBarItem(listOf(button("a", ButtonRole.PRIMARY), button("b", ButtonRole.PRIMARY)))
        }
        assertFailsWith<IllegalArgumentException> { ButtonBarItem(listOf(button("d", ButtonRole.DANGER))) }
    }

    @Test
    fun `a nested screen item names exactly one of an inline screen or a registry id`() {
        assertFailsWith<IllegalArgumentException> { NestedScreenItem(id = "n", title = "n") }
        val inline = CatalogScreen(id = "s", title = "s", groups = { emptyList() })
        assertEquals("s", NestedScreenItem(id = "n", title = "n", inline = inline).resolve()?.id)
        assertNull(NestedScreenItem(id = "n", title = "n", registryId = "nothing_registers_this").resolve())
    }

    @Test
    fun `a choice reads its label, and its tone when the options have tones`() {
        val item = ChoiceItem(
            id = "c",
            title = "c",
            options = listOf(ChoiceOption("a", "Ask first", NoticeTone.Caution), ChoiceOption("b", "Blocked", NoticeTone.Danger)),
            current = "a",
            onSelect = { _, _ -> },
        )
        assertEquals("Ask first", item.currentLabel())
        assertTrue(item.toned)
        assertEquals(NoticeTone.Caution, item.currentTone())
    }

    @Test
    fun `a pageScreen is a screen whose layout is the one it was given`() {
        val screen = pageScreen(id = "p", title = "p", layout = CatalogLayout.CATEGORIES) { CatalogPage(groups = emptyList()) }
        assertEquals(CatalogLayout.CATEGORIES, screen.layout)
    }

    @Test
    fun `a job row with no progress has no look, and one with a fraction does`() {
        assertNull(ActionItem("a", "a").progressLook)
        assertEquals(JobLook.of(0.5f), ActionItem("a", "a", progress = 0.5f).progressLook)
    }

    @Test
    fun `a row with no action is inert and a text block never takes A`() {
        assertTrue(ActionItem("a", "a").isInert)
        assertTrue(TextBlockItem("t", "text").isInert)
        assertEquals(false, ActionItem("a", "a", run = {}).isInert)
    }
}
