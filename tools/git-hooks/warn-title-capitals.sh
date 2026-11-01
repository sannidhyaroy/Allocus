#!/bin/sh
# SPDX-License-Identifier: AGPL-3.0-or-later
#
# Commit titles are lowercase by convention, product names included, but not rigidly: a capital is fine where it is
# needed for accuracy. So this only points it out and never stops a commit. Code names go in backticks, and what is
# inside them is not checked.

title=$(head -n 1 "$1")
case "$title" in
    fixup!* | amend!* | squash!*) exit 0 ;;
esac

# Only what follows `type(scope): ` counts.
text=${title#*: }
plain=$(printf '%s' "$text" | sed 's/`[^`]*`//g')
capitals=$(printf '%s' "$plain" | grep -o '[A-Z][A-Za-z0-9.-]*' | tr '\n' ' ')

if [ -n "$capitals" ]; then
    echo "Note: the commit title has capitals: ${capitals}"
    echo "Titles are lowercase by convention, product names included. Keep a capital only where accuracy needs it"
    echo "(an acronym or a name that reads wrongly otherwise); lowercase the rest, and put code names in backticks."
fi
exit 0
