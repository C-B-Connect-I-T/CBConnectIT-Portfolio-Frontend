# C.B. Connect I.T. Portfolio Frontend

The website of C.B. Connect I.T., live at [cb-connect-it.com](https://cb-connect-it.com): a public portfolio
(services, projects, experience, testimonials, contact) and an `/admin` back office to manage that content.
It is built with [Kobweb](https://kobweb.varabyte.com/) (Kotlin/JS, Compose HTML) and our own
[MaterialKobweb](https://github.com/C-B-Connect-I-T/MaterialKobweb) components, and reads everything from the
[Portfolio Backend](https://github.com/C-B-Connect-I-T/CBConnectIT-Portfolio-Backend) (Ktor).

Contributors and AI assistants: read [`AGENTS.md`](AGENTS.md) for the architecture, conventions and git
workflow.

## Requirements

- JDK 21 installed (Gradle runs its daemon on it; your default JDK may be newer)
- The [Kobweb CLI](https://github.com/varabyte/kobweb-cli) (`brew install varabyte/tap/kobweb`)
- IntelliJ IDEA or Android Studio, optional
- A running backend for real data (see the backend's README), or point `BASE_URL` at the develop environment

## Run it

```sh
cd site
BASE_URL=http://localhost:8080 kobweb run
```

Open [http://localhost:8081](http://localhost:8081). The site reloads when you change code; press `Q` to stop.
The back office is at `/admin`.

## Check it

```sh
./gradlew detektJsMain   # lint
./gradlew assemble       # build
```

CI runs both on every pull request.

## Modules

| Module | Contents |
|---|---|
| `site` | App entry point, theme, global setup, static files |
| `landing` | Public pages |
| `backoffice` | `/admin` pages |
| `core` | Navigation, MVI and ViewModel plumbing, shared components and styles |
| `data` | Networking, repositories, DTOs and domain models |

## Deployment

GitHub Actions exports the site per environment into `.kobweb-export/<env>/` and Jenkins deploys that
pre-built export in a small Docker image. Develop deploys on every merge to `main`; staging and production are
started by hand and released with a tag. See [`AGENTS.md`](AGENTS.md#deployment) and the ADRs in
[`docs/adr/`](docs/adr/).
