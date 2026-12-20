package cbconnectit.portfolio.web.navigation

import cbconnectit.portfolio.web.data.models.domain.Tag
import cbconnectit.portfolio.web.utils.decodeReturnUrl
import cbconnectit.portfolio.web.utils.encodeReturnUrl
import kotlin.test.Test
import kotlin.test.assertEquals

class NavigationTest {

    private fun tag(id: String) = Tag(id = id, name = "Tag $id", slug = "tag-$id", createdAt = "", updatedAt = "")

    @Test
    fun publicRoutes() {
        assertEquals("/", Navigation.Screen.Home.route)
        assertEquals("/services", Navigation.Screen.Services.route)
        assertEquals("/projects", Navigation.Screen.Projects.route)
    }

    @Test
    fun servicePageRouteUsesTheSlugAsPathSegment() {
        assertEquals("/services/android-development", Navigation.Screen.Services.getService("android-development"))
    }

    @Test
    fun serviceSectionAnchorUsesTheSlug() {
        assertEquals("#android-development", Navigation.Screen.Services.getServiceSection("android-development"))
    }

    @Test
    fun projectPageRouteUsesTheSlugAsPathSegment() {
        assertEquals("/projects/pokedex", Navigation.Screen.Projects.getProject("pokedex"))
    }

    @Test
    fun aSlugIsEncodedAsOnePathSegment() {
        assertEquals("/projects/a%2Fb%20c", Navigation.Screen.Projects.getProject("a/b c"))
    }

    @Test
    fun tagQueryListsTheTagSlugsCommaSeparated() {
        val route = Navigation.Screen.Projects.getByTagQuery(listOf(tag("a"), tag("b")))

        assertEquals("/projects?tags=tag-a,tag-b", route)
    }

    @Test
    fun tagQueryWithoutTagsIsTheUnfilteredList() {
        assertEquals("/projects", Navigation.Screen.Projects.getByTagQuery(emptyList()))
    }

    @Test
    fun adminIndexRoutes() {
        assertEquals("/admin", Navigation.Screen.Admin.Home.route)
        assertEquals("/admin/companies", Navigation.Screen.Admin.Companies.Index.route)
        assertEquals("/admin/tags", Navigation.Screen.Admin.Tags.Index.route)
        assertEquals("/admin/job-positions", Navigation.Screen.Admin.JobPositions.Index.route)
        assertEquals("/admin/experiences", Navigation.Screen.Admin.Experiences.Index.route)
        assertEquals("/admin/testimonials", Navigation.Screen.Admin.Testimonials.Index.route)
        assertEquals("/admin/services", Navigation.Screen.Admin.Services.Index.route)
        assertEquals("/admin/projects", Navigation.Screen.Admin.Projects.Index.route)
        assertEquals("/admin/settings", Navigation.Screen.Admin.Settings.route)
    }

    @Test
    fun manageRouteWithoutIdCreates() {
        assertEquals("/admin/projects/manage", Navigation.Screen.Admin.Projects.Manage().route)
    }

    @Test
    fun manageRouteWithIdEdits() {
        assertEquals("/admin/projects/manage?id=p-1", Navigation.Screen.Admin.Projects.Manage("p-1").route)
        assertEquals("/admin/tags/manage?id=t-1", Navigation.Screen.Admin.Tags.Manage("t-1").route)
    }

    @Test
    fun loginRouteWithoutReturnTo() {
        assertEquals("/admin/login", Navigation.Screen.Admin.Login().route)
    }

    @Test
    fun loginRouteCarriesAnEncodedReturnToThatDecodesBack() {
        val returnTo = "/admin/projects/manage?id=p-1&x=é"

        val route = Navigation.Screen.Admin.Login(returnTo).route

        val encoded = route.substringAfter("/admin/login?returnTo=")
        assertEquals(encodeReturnUrl(returnTo), encoded)
        assertEquals(returnTo, decodeReturnUrl(encoded))
    }
}
