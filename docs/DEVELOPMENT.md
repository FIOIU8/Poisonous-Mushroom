# Developer guide

[简体中文](DEVELOPMENT.zh-CN.md) · [Player guide](../README.md)

## Build and test locally

Use a Java 21 JDK and run the checked-in Gradle Wrapper from the repository root. The first build needs network access for Gradle, NeoForge, and Minecraft dependencies. No system Gradle installation is needed.

| Task | macOS / Linux | Windows PowerShell |
| --- | --- | --- |
| Build the mod JAR | `./gradlew build` | `.\gradlew.bat build` |
| Run dedicated server GameTests | `./gradlew runGameTestServer` | `.\gradlew.bat runGameTestServer` |
| Run the graphical client smoke test | `./gradlew runClientSmoke` | `.\gradlew.bat runClientSmoke` |
| Start the development client | `./gradlew runClient` | `.\gradlew.bat runClient` |

The preview artifact is `build/libs/poisonousmushroom-0.0.1-preview.jar`. The test mod and test arena are not packaged into it. The server suite covers brewing, world generation, damage, block breaking, environmental effects, and loot. `runClientSmoke` needs a graphical session and tests behaviors such as full-screen mirroring, ore outlines through walls, and Overweight cracks. The Linux release workflow does not run the graphical test.

For manual testing, enable commands in a development world:

```mcfunction
/give @s poisonousmushroom:poisonous_mushroom 8
/effect give @s poisonousmushroom:hallucination 30 0
/effect give @s poisonousmushroom:paralysis 30 0
/effect give @s poisonousmushroom:heavy 90 0
/effect give @s poisonousmushroom:reach 60 2
/effect give @s poisonousmushroom:prospecting 60 0
/effect clear @s
```

Check mirrored inventory clicks and text, item use under Paralysis, uninterrupted cracks while moving on one block, and ores two versus three blocks away. For Reach III, check attack and placement distances and the arm model in first and third person.

## Project layout

- `src/main/java/`: effect registration, server-side gameplay, and client rendering and controls.
- `src/main/resources/`: translations, textures, shaders, world generation, and data pack tags. `data/poisonousmushroom/tags/block/` contains the `kindling`, `fertilizable`, and `prospectable_ores` lists. The ore list includes the common `c:ores` tag.
- `src/gameTest/`: dedicated server tests, the client smoke test, and the test arena.
- `tools/`: run `node tools/generate-resources.mjs` to regenerate generated resources and `node tools/generate-test-arena.mjs` to regenerate the arena. Node.js is not needed to build from checked-in files.

## Publish on GitHub

The [release workflow](../.github/workflows/release.yml) builds pull requests and pushes to `main`. A push of a `v*` tag starts the same build and tests. Publication proceeds only after the tests pass and the tag matches `v` plus `mod_version` in `gradle.properties`. It attaches the tested JAR to a GitHub Release. Versions with a suffix such as `-preview` are published as pre-releases and do not become the latest stable release.

For the first release, create an empty GitHub repository and add its clone URL as `origin`. Enable GitHub Actions and make sure repository or organization policy allows the release job to use its `contents: write` permission. The job uses GitHub's built-in token; no personal token or repository secret is needed.

```bash
git remote add origin 'YOUR_GITHUB_CLONE_URL'
git push -u origin main
git push origin v0.0.1-preview
```

Skip `git remote add` if `origin` already points to the right repository. The commands assume the local release tag already exists. To create it on a clone where it is missing, first confirm that the commit you want to publish is checked out, then run `git tag -a v0.0.1-preview -m "Poisonous Mushroom 0.0.1-preview"` before pushing the tag.

For subsequent releases, update `mod_version`, commit it, and tag that commit with the matching `v<version>` tag. Push the branch and the specific tag. Check **Actions** for failures and **Releases** for the new JAR. Re-run a failed workflow after fixing external issues; if the tagged source itself must change, use a new version rather than moving a published tag.

If a pushed tag did not trigger the release, select **Actions → Build and release → Run workflow** on `main` and enter the existing tag. This builds the tagged source, not the current tip of `main`.

The mod's existing license declaration is **All Rights Reserved**. [TEMPLATE_LICENSE.txt](../TEMPLATE_LICENSE.txt) applies to the NeoForge template files, not the entire mod. Publishing the repository does not change those terms.
