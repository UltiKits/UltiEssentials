# Review precedents

- Destination dialogs (#165) may use the plain dialog for names with glyphs the panel font cannot measure. Preserve the original name and the ability to select it.
- Destination clicks (#165) use the teleport service directly. Command-only interception does not cover clicks. Keep permission checks and teleport events in the shared path and avoid synthetic command events.
- Equipment inspection (#170) uses plain dialog options for hover details. Selecting a row dismisses the read-only snapshot. Run `/armorsee` again to refresh it.
- Disabling the Tab feature on reload (#174) stops future updates. Online players may still see the last header and footer until they reconnect or another plugin replaces them. Clearing the display on reload could erase another plugin’s content.
