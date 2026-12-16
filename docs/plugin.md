# plugin

The Aster server plugin (`org.hanayori.aster.AsterPlugin`). It bundles every module and must be installed in
`plugins/`; your plugins depend on it (`depend: [ Aster ]` or a `paper-plugin.yml` server dependency with
`join-classpath: true`).

- Loads `POSTWORLD`, Folia supported.
- Optional soft dependency on PlaceholderAPI (enables `%placeholders%` in scoreboard, tab and name tags).
- Disabling Aster stops every Aster plugin's container.

## Commands

| Command | Description |
|---------|-------------|
| `/aster version` | Shows the installed Aster version |
