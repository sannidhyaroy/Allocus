#!/bin/sh
# SPDX-License-Identifier: AGPL-3.0-or-later
#
# Builds report/main.pdf with latexmk inside a TeX Live container, so podman is all that's needed. The image is built
# from report/Containerfile on first use, and again whenever that file changes, since its tag carries the file's hash.
# The whole repository is mounted, so the report can read the experiment results in results/. Extra arguments go to
# latexmk, such as -C to remove everything it built.

set -eu

root=$(cd "$(dirname "$0")/.." && pwd)
tag="allocus-report:$(sha256sum "$root/report/Containerfile" | cut -c1-12)"

if ! podman image exists "$tag"; then
    podman build --tag "$tag" --file "$root/report/Containerfile" "$root/report"
fi

exec podman run --rm --volume "$root:/work" --workdir /work/report "$tag" \
    latexmk -pdf -interaction=nonstopmode -halt-on-error "$@" main.tex
