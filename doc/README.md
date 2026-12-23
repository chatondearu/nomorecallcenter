# Technical documentation

English docs for operators and integrators.

| Page | Contents |
| ---- | -------- |
| [local-development.md](local-development.md) | **Contributors:** Nix/direnv, compose, admin dev, Android, ports, `.env` |
| [../design/README.md](../design/README.md) | **Design loop:** routes, Playwright captures (`cda-design-loop`) |
| [../design/android-emulator.md](../design/android-emulator.md) | **Planned:** emulator screenshots for the APK |
| [api.md](api.md) | REST API contracts |
| [configuration.md](configuration.md) | Environment variables |
| [deployment.md](deployment.md) | Compose / OCI (GHCR) / full self-host smoke |
| [android-release.md](android-release.md) | Signed APK: key setup, workstations, backup, release steps |
| [../NOTICE](../NOTICE) | AGPL + ARCEP LO 2.0 / CC BY-SA list attribution |
| [../android/README.md](../android/README.md) | Android build, GitHub Release, F-Droid notes |

The public Nuxt app (`@nmcc/app`, port 3000) serves a French landing: the hero “Un téléphone silencieux, un contrôle limpide.”, a phone mock of one silently rejected call, three steps, and links to the self-host smoke in [deployment.md](deployment.md#full-self-host-smoke) and the F-Droid notes in [android/README.md](../android/README.md#f-droid-oriented-notes). It does not offer open signup.

Product requirements and plans live under `prd/` and `plans/`.
