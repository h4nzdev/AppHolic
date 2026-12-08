# AppHolic Workspace Rules

## UI Navigation: Prefer Activities Over Modals

1. **Default to Dedicated Activities**:
   - Always create a dedicated full-screen `Activity` (registered in `AndroidManifest.xml`) for any screen that involves user input, forms, creation/editing flows, management lists, detail views, or notification/reminder centers.
   - Do not use `AlertDialog`, `MaterialAlertDialogBuilder`, or `BottomSheetDialog` for forms, data entry, multi-action menus, or rich detail views.

2. **Allowed Modal Usage (Informational Only)**:
   - Only use modals when displaying brief, read-only informational content with no actionable input fields, or simple binary confirmations (e.g., confirming a destructive removal or sign-out).
