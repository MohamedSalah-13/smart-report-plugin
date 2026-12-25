# Releasing

A release is a git tag, and a tag, once pushed, is never moved or deleted. [JitPack](https://jitpack.io) builds a tag
the first time someone asks for it (`com.github.MohamedSalah-13.smart-report-plugin:<module>:vX.Y.Z`) and serves what
it built. From 3.0.0 the tag also goes to [Maven Central](#maven-central)
(`io.github.mohamedsalah-13:<module>:X.Y.Z`), once someone presses Publish there. A release is therefore a tag that
JitPack has built and Central has published.

With Claude Code, the `release-notes` skill writes the changelog entry and the GitHub release. `maven-release-tag`
merges the branch into `master` locally and pushes `master` with the tag; since 2026-12-25 GitHub refuses that push
(step 1 before the tag), so a release goes by steps 4 to 9 below. Neither skill does the hardware check or the steps
after the tag.

## Adding to the public API

A new option is a new method or builder step, never a new component of a public record (`PdfStyle`,
`ColumnDefinition`, `Paper`, `PreviewTexts`, ...). A new component breaks, at the source level, every record pattern
that takes the record apart, even when the old constructor is kept. japicmp checks binary compatibility only, so the
build does not catch it: 2.8.0 needed an upgrade note because `ColumnDefinition` got `total`. 2.9.0 followed the rule:
the document font and the strict glyph mode were methods of `PdfDocument`, not components of `PdfStyle`. Since 3.0.0
an option of how a document is written is a `with` method of `PdfOptions` (a class, not a record, for this reason),
such as `withFont(PdfFont)` and `withFailOnMissingGlyphs(boolean)`, not a new method of `PdfDocument`.

The Javadoc of the public API is in English (2.11.0), so the javadoc jar and an IDE read for everyone; internal
`//` comments may stay in Arabic. A broken `{@link}` fails the build (doclint).

## Before the tag

1. **Merge** the work into `master` through pull requests, with CI green. Since 2026-12-25 GitHub holds `master` to
   it, with the ruleset `master: CI before merge` (Settings, Rules, Rulesets): a pull request is merged only once the
   four "Build and test" jobs have passed on it, and a commit they have not passed is refused when it is pushed to
   `master` directly, the maintainer's too. The ruleset names the four jobs, so it changes with the matrix of
   [ci.yml](.github/workflows/ci.yml): a pull request waits for ever for a job that no longer runs.
2. **Hardware check**, for a release that touches printing: anything in how a page, a receipt, a label or a barcode is
   drawn, in how a job goes to a printer, in the cash drawer, or in printing from the preview window. The tests print
   to a fake printer, so only a real one shows whether a receipt is cut, a drawer opens or a barcode scans. 2.11.0 went
   out with an EAN-13 that did not fit a 40 mm label at 203 dpi; a dry run of the check found it, and 2.11.1 fixed it.
   - Run every check (`all`) of [docs/HARDWARE-CHECK.md](docs/HARDWARE-CHECK.md) on the `master` to be tagged, after
     `./mvnw -q install -DskipTests` so that it runs this code. Use a receipt printer and an A4 printer with paper in
     it; "Microsoft Print to PDF" does not count.
   - Put `hardware-check-report.md` in a comment on
     [#42](https://github.com/MohamedSalah-13/smart-report-plugin/issues/42), with the commit it ran on.
   - A failed check is an issue of its own. What this release adds or changes is fixed before the tag, through a pull
     request, and the check is run again; a fault that an earlier release has too may wait for its own fix.
   - A check with no device to run it on stays "skipped" and is named in the comment, never counted as passed. If it
     is the one that covers what this release changes, the maintainer decides whether to wait for the device.

   A release that touches nothing of this (documentation, the build) skips the step. One that touches only the
   grouped Excel report runs check K.
3. **Pick the version**, `vMAJOR.MINOR.PATCH`: a new feature is a minor version, a fix a patch. A binary-incompatible
   change to the public API needs a major version: the API check (japicmp, step 6) fails the build otherwise. It does
   not see a new component in a public record ([Adding to the public API](#adding-to-the-public-api)).
4. **Release notes**, one commit (`docs: release notes for X.Y.Z`) on a branch `release/X.Y.Z`:
   - `CHANGELOG.md`: a `## [X.Y.Z] - YYYY-MM-DD` entry with Added / Changed / Fixed.
   - The "What's New" section of `README.md` and "ما الجديد" of `README.ar.md`: a `### X.Y.Z` section on top.
   - The version lines, in the Installation section of both READMEs and in the dependency snippets of
     `claude-skill/pdf-print/SKILL.md`: `<version>X.Y.Z</version>` for Maven Central and `<version>vX.Y.Z</version>`
     for JitPack. Then the "from `vX.Y.Z`" notes in `SKILL.md` for what is new.

   `DocumentationAgreesTest` (in `smart-report-api`) fails the build when one of these is forgotten. Every version
   line of the three files must name the newest release of `CHANGELOG.md`, which must not be older than the poms'
   version. The "What's New" headings of both READMEs must match. The two READMEs must have the same sections and
   examples in the same order, and every example must be the same code in both, comments and the text inside strings
   left out. So a section or an example goes into both READMEs in the same change.
5. **Bump the poms**, one commit on the same branch (`chore: bump version to X.Y.Z`): the `<version>` of the parent
   `pom.xml` and the `<parent>` version of the five module poms.
   `git grep -n "<version>X.Y.Z</version>" -- '*pom.xml'` lists six lines.
6. **Build**: `./mvnw verify`. Every test, and the API check of each module against `api.baseline.version`, the last
   release. `./mvnw` is Maven 3.10.3, the Maven JitPack uses too (it runs `./mvnw install -DskipTests` when the
   repository has the wrapper).
7. **Merge the release branch** through a pull request, once CI is green on it, and bring the local `master` up to
   it: `git pull --ff-only origin master`. The two commits cannot be pushed to `master` directly (step 1).
8. **Tag** the merge commit, annotated: `git tag -a vX.Y.Z -m "Release vX.Y.Z"`. 3.2.0 to 3.2.3 were tagged so.
9. **Push** the tag: `git push origin vX.Y.Z`.

## After the tag

1. **JitPack.** The tag starts the [JitPack workflow](.github/workflows/jitpack.yml)
   ([`jitpack-check.sh`](.github/scripts/jitpack-check.sh)): it asks JitPack for the tag, waits up to 20 minutes for
   the build (JitPack gives one up to 15), and downloads every module's jar. The run's summary says what JitPack did;
   a red run means users cannot download the release (see below). To check a tag again:
   `gh workflow run jitpack.yml -f tag=vX.Y.Z`, or `bash .github/scripts/jitpack-check.sh vX.Y.Z` from the
   repository root. CI runs on the tag as well.
2. **GitHub release**, once JitPack has built the tag, so that no release page points at a version that cannot be
   downloaded: `gh release create vX.Y.Z --title vX.Y.Z --notes-file <notes>`, with the changelog entry as notes.
3. **Move the API baseline**: set `api.baseline.version` in the parent `pom.xml` to `vX.Y.Z`, through a pull request
   (`build: compare the API with vX.Y.Z`), and check it with `./mvnw verify`. Only once JitPack has built the tag:
   the API check downloads the baseline's jars from JitPack, so a baseline JitPack cannot serve fails every build.
   The JitPack run's summary names the line to change. It does not open the pull request itself: this repository
   does not let GitHub Actions open pull requests, and CI does not run on a pull request opened by a workflow, so
   the API check that the change is for would not run on it.
4. **Maven Central.** The tag starts the [Maven Central workflow](.github/workflows/central.yml), which uploads it. Once
   CI and the JitPack run are green, press **Publish** on
   [central.sonatype.com](https://central.sonatype.com/publishing/deployments) (below). The READMEs already name the
   version, so publish the same day. It can be downloaded once
   `https://repo1.maven.org/maven2/io/github/mohamedsalah-13/smart-report-pdf/X.Y.Z/` answers, usually within half
   an hour.

## Maven Central

A second home for a release, under a groupId of its own and a version without the `v` (`X.Y.Z`), from 3.0.0 on
([#36](https://github.com/MohamedSalah-13/smart-report-plugin/issues/36)). Releases before it are on JitPack only, and
JitPack stays for the programs that use it.

The [Maven Central workflow](.github/workflows/central.yml) runs on a tag once the repository variable
`CENTRAL_PUBLISH` is `true`. It builds the tag, signs every file (the `central` profile of the parent pom) and uploads
the bundle, which Central validates. It does not publish. Once CI and the JitPack run are green on the tag, press
**Publish** on [central.sonatype.com](https://central.sonatype.com/publishing/deployments), or **Drop** to throw the
upload away. **A published version can never be changed or deleted**; what is wrong in it is fixed in the next one.
To upload a tag again, after a failed run or a **Drop**: `gh workflow run central.yml -f tag=vX.Y.Z`. The tag runs of
3.0.0 and 3.0.1 failed with "The secret MAVEN_GPG_KEY is not set" (an empty secret, step 4 below) and were uploaded
again this way.

Once, for the first release (all done):

1. **Account and namespace** (done, 2026-12-02). The account on [central.sonatype.com](https://central.sonatype.com)
   signs in with GitHub; its verified namespace, under *View Namespaces*, is `io.github.mohamedsalah-13`, all in lower
   case.
2. **groupId** (done, 2026-12-02). That namespace is the groupId of the parent `pom.xml` and of the `<parent>` of the
   five module poms: Central does not take `com.github.…`. `api.baseline.groupId` keeps JitPack's, since the baseline
   comes from there. JitPack serves the modules under its own coordinates whatever the groupId is, but a pom it cannot
   read it leaves out and still says "ok". So a change to the poms goes to a branch first, and
   `bash .github/scripts/jitpack-check.sh <first 10 characters of the commit>` checks every jar and pom of it.
3. **Signing key.** `gpg --full-generate-key`, then `gpg --keyserver keyserver.ubuntu.com --send-keys <key id>`. The
   name and the email address of the key become public. Keep a copy of the private key and its passphrase outside the
   repository.
4. **Secrets** (`gh secret set <name>`): `CENTRAL_USERNAME` and `CENTRAL_PASSWORD`, the two halves of a
   [user token](https://central.sonatype.com/usertoken); `MAVEN_GPG_KEY`, the output of
   `gpg --armor --export-secret-keys <key id>`; `MAVEN_GPG_PASSPHRASE`. On Windows run it in Git Bash, from the
   repository's folder: Git for Windows' `gpg` holds the key and is not on the PATH of cmd or PowerShell, and
   `gh secret set` stores an empty secret, without a word, when the command before the pipe is not found:
   `gpg --armor --export-secret-keys <key id> | gh secret set MAVEN_GPG_KEY`. GitHub never shows a secret again, so
   the first upload is what tells whether it holds the key.
5. **Switch it on**: `gh variable set CENTRAL_PUBLISH --body true`.
6. **After the first published release**, add its coordinates to the Installation section of both READMEs and to
   `claude-skill/pdf-print/SKILL.md` (done with 3.0.1). A program takes the library from one place or the other,
   never both: to Maven they are two libraries, and every class would be there twice.

To see the signed bundle without uploading anything, with the key and the passphrase in `MAVEN_GPG_KEY` and
`MAVEN_GPG_PASSPHRASE`: `./mvnw -Pcentral deploy -DskipTests -DskipUpload=true`. The bundle is
`target/central-publishing/central-bundle.zip`.

## When JitPack fails

The JitPack run fails with JitPack's message, its first Maven errors, and the build log
(`https://jitpack.io/com/github/MohamedSalah-13/smart-report-plugin/vX.Y.Z/build.log`).

- **Never move or delete the tag.** Someone may already depend on it, and JitPack keeps the result of the build it
  made. One version must always mean one content.
- **Fix the build on `master`** through a pull request: CI runs JitPack's own build command, so it shows whether
  JitPack will build the next tag.
- **Release the next patch version** with the same content plus the fix, and say in its changelog entry and "What's
  New" that the failed version cannot be downloaded and this one replaces it. Make no GitHub release for the failed
  tag, and do not move the API baseline to it.

That is what happened to 2.7.0: without a Maven wrapper JitPack built it with Maven 3.6.3, which the API check's
plugin refuses, so `v2.7.0` has no jars. 2.7.1 is the same release with a Maven 3.9.16 wrapper.

If the run says that JitPack **did not finish** (exit code 2) rather than that the build failed, JitPack was slow or
unreachable: run the check again later. A build that failed for a reason outside the repository can be deleted by a
maintainer signed in on jitpack.io and requested again ([Rebuilding](https://docs.jitpack.io/building/#rebuilding));
the tag stays as it is.
