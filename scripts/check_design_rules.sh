#!/bin/sh
# Fails CI when design.md rules are violated: outlined components, raw M3 sheets/dialogs outside the
# wrapper files, or stock M3 buttons that bypass the glass-aware ui.kit.
# Usage: scripts/check_design_rules.sh  (run from the repo root)
SRC=app/src
command -v rg >/dev/null || { echo 'Ripgrep is required for the design check.' >&2; exit 2; }
fail=0
WRAPPERS='ui/containment/PetalTransientSurfaces.kt|ui/kit/PetalKit.kt'

hits=$(rg --no-heading -n -g '*.kt' '(^|[^A-Za-z.])(OutlinedTextField|OutlinedCard|OutlinedIconButton)\(|androidx\.compose\.material3\.(OutlinedTextField|OutlinedCard|OutlinedButton)' $SRC | rg -v "$WRAPPERS")
if [ -n "$hits" ]; then echo "Outlined M3 components are not allowed:"; echo "$hits"; fail=1; fi

hits=$(rg --no-heading -n -g '*.kt' '(^|[^A-Za-z.])ModalBottomSheet\(|material3\.ModalBottomSheet\(' $SRC | rg -v "$WRAPPERS|compose/menu/PetalPagePreviewBridge.kt")
if [ -n "$hits" ]; then echo "Use PetalSheet instead of ModalBottomSheet:"; echo "$hits"; fail=1; fi

hits=$(rg --no-heading -n -g '*.kt' '(^|[^A-Za-z.])(AlertDialog|BasicAlertDialog)\(|material3\.(Basic)?AlertDialog\(' $SRC | rg -v "$WRAPPERS|fun ")
if [ -n "$hits" ]; then echo "Use PetalAlertDialog / PetalMaterialAlertDialog / PetalDialog / PetalDialogFrame:"; echo "$hits"; fail=1; fi

hits=$(rg --no-heading -n -g '*.kt' '(^|[^A-Za-z.])(DropdownMenu|DropdownMenuItem|SuggestionChip|AssistChip)\(' $SRC | rg -v "$WRAPPERS|ui/containment/PetalContainment.kt|fun ")
if [ -n "$hits" ]; then echo "Use PetalPopupMenu / PetalPopupMenuItem / PetalSuggestionChip / PetalAssistChip:"; echo "$hits"; fail=1; fi

exit $fail
