#!/bin/sh
# SPDX-License-Identifier: AGPL-3.0-or-later
#
# Rejects a push that carries a commit without a valid signature, so an unsigned or badly signed one cannot reach a
# remote by accident. Only the commits being pushed are checked; the range comes from prek's pre-push environment.

zero=0000000000000000000000000000000000000000
from=${PRE_COMMIT_FROM_REF:-$zero}
to=${PRE_COMMIT_TO_REF:-HEAD}

# Deleting a branch pushes no commits.
[ "$to" = "$zero" ] && exit 0

# A new branch has no remote side to compare with, so everything no remote has yet is checked.
if [ "$from" = "$zero" ]; then
    commits=$(git rev-list "$to" --not --remotes)
else
    commits=$(git rev-list "$from..$to")
fi

# `%G?` is N for no signature, B for a bad one and R for one made with a revoked key.
bad=""
for commit in $commits; do
    status=$(git log -1 --format='%G?' "$commit")
    case "$status" in
        N | B | R) bad="${bad}$(git log -1 --format='  %h %s' "$commit")
" ;;
    esac
done

if [ -n "$bad" ]; then
    echo "Push rejected: these commits are not signed (or the signature is bad):"
    printf '%s' "$bad"
    echo "Re-sign them, for example with: git rebase --force-rebase -S <the commit before the first one>"
    exit 1
fi
exit 0
