# Messages — project rules for Claude

Fossify Messages fork being redesigned for elderly users. This repo has no
`docs/elderly-spec/` of its own yet — the shared spec lives in the sibling
Clock repo; read its README before touching UI code:
`~/StudioProjects/Clock/docs/elderly-spec/`

## Rules (apply to this and the sibling Fossify forks: Clock, Camera, Contacts, Phone)

- **Stay on the Fossify Commons design system.** Reuse Commons theming,
  colors, and components; the app must keep looking like a Fossify app (and
  like Fossify Messages specifically) — just bigger and simpler per the
  spec. Don't invent a new visual language.
- **Follow standard Fossify conventions**: Kotlin, existing package layout
  (`activities/`, `dialogs/`, `extensions/`, …), match surrounding code
  style, keep lint baselines updated the way the repo already does.
- **Permissions**: UI-only work must not add Android permissions. If a change
  genuinely needs a new permission, stop and ask first.
- **Build/iterate loop**: when implementing spec screens, build and run on an
  emulator, take screenshots, compare against the wireframes, and iterate
  until the screen matches. Don't declare a screen done from code alone.
- **Asking questions**: batch decisions into interactive multiple-choice
  questions (AskUserQuestion) instead of long lists the user must type
  answers to.
- The keyboard's suggestion strip (HeliBoard, a separate project) now carries
  its own pinned voice key — Messages' own floating voice pill was removed
  from the KEYBOARD input mode as a result (kept for IDLE/LISTENING). Don't
  reintroduce a duplicate without checking HeliBoard's state first.
