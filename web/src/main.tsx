import { QueryClient, QueryClientProvider } from "@tanstack/react-query"
import { createRootRoute, createRoute, createRouter, RouterProvider } from "@tanstack/react-router"
import { createRoot } from "react-dom/client"
import colors from "../../shared/colors.json"
import { About } from "./About"
import { initLanguage } from "./i18n"
import "./style.css"

const root = createRootRoute()
const router = createRouter({
  routeTree: root.addChildren([
    createRoute({ getParentRoute: () => root, path: "/", component: About }),
    createRoute({ getParentRoute: () => root, path: "/about", component: About }),
  ]),
})

for (const [name, value] of Object.entries(colors)) {
  document.documentElement.style.setProperty(`--${name}`, value)
}

const queryClient = new QueryClient()
await initLanguage(navigator.languages)
const container = document.getElementById("root")
if (!container) throw new Error("Missing root element")
createRoot(container).render(
  <QueryClientProvider client={queryClient}>
    <RouterProvider router={router} />
  </QueryClientProvider>,
)
