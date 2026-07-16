# Fixing the GitHub Actions build

## The real problem
This has nothing to do with the pom.xml (I reverted that back to targeting
Java 21, which is correct). The actual issue is your workflow file,
`.github/workflows/lovable-build.yml`, which installs **JDK 17** via
`actions/setup-java@v4`:

```yaml
- uses: actions/setup-java@v4
  with:
    distribution: temurin
    java-version: 17        # <-- this is the problem
    cache: maven
```

Paper's real `paper-api` artifact (the actual one downloaded from
`repo.papermc.io`, not anything I built) has been compiled with Java 21
bytecode since Minecraft 1.20.5 — Paper genuinely requires a JDK 21 compiler
now, not just a JDK 21 *runtime*. A JDK 17 `javac` binary cannot read Java 21
class files at all, no matter what `--release`/`--target` you set in the pom
— that's what "class file has wrong version 65.0, should be 61.0" means.
Setting `<release>17</release>` in the pom (which I tried in the previous
round) can't fix this, because the limitation is in the compiler binary
itself, not in the compiler flags.

## The fix
In `.github/workflows/lovable-build.yml`, change:

```yaml
    java-version: 17
```
to:
```yaml
    java-version: 21
```

That's the only change needed. The `pom.xml` in this drop already targets
Java 21 correctly (`<java.version>21</java.version>`), matching what Paper
actually requires and what your server should be running anyway (Paper
1.21.x server jars require a Java 21 JVM to even launch).

## Why my earlier "fix" was wrong
Last round I lowered the pom to target Java 17, assuming Paper 1.21 only
needed 17 like some earlier Paper versions. That was incorrect — I should
have caught that Paper moved to requiring Java 21 at 1.20.5. Apologies for
the extra round-trip; the pom is back to the correct value now, and the
actual fix is the one-line workflow change above.
