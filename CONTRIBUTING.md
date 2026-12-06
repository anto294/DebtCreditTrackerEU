# Contributing

- Code, comments, identifiers, commit messages and keys are in **English**. Text shown to the user
  lives only in `values/strings.xml` (English) and `values-it/strings.xml` (Italian): every new
  string goes in both.
- One commit per logical change, [Conventional Commits](https://www.conventionalcommits.org/) style
  (`feat:`, `fix:`, `docs:`, `test:`, `chore:`).
- Before opening a pull request run:

  ```bash
  ./gradlew lintDebug testDebugUnitTest assembleRelease
  ./gradlew connectedDebugAndroidTest   # needs an emulator or a device
  ```

- Open pull requests against `main`; CI (`CI success`) must be green.
