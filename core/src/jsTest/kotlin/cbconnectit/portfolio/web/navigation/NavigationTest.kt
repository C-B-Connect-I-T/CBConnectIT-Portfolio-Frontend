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
    fun serviceDetailRouteUsesTheServiceIdQuery() {
        assertEquals("/services/service/?serviceId=s-1", Navigation.Screen.Services.getService("s-1"))
    }

    @Test
    fun projectRouteUsesTheProjectIdQuery() {
        assertEquals("/projects/?projectId=p-1", Navigation.Screen.Projects.getProject("p-1"))
    }

    @Test
    fun tagQueryNumbersEveryTagFromOne() {
        val route = Navigation.Screen.Projects.getByTagQuery(listOf(tag("a"), tag("b")))

        assertEquals("/projects/?tag1=a&tag2=b", route)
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
