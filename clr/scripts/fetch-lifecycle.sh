#!/usr/bin/env bash
# Downloads the androidx.lifecycle / savedstate / Compose runtime ports published by BierDav/dotktx.compose
# (branch clr/compose-ui, fixed release ci-clr-compose-ui-91) into artifacts/feed and prints MSBuild
# properties with their versions, which are the lowest that the built packages accept, not the only ones: an app must be
# able to take newer ones. Exits 2 when the lifecycle packages are not published yet.
set -euo pipefail
cd "$(dirname "$0")/.."
feed=artifacts/feed
mkdir -p "$feed"
gh release download ci-clr-compose-ui-91 -R BierDav/dotktx.compose -D "$feed" --clobber -p 'DotKtX.*.nupkg' >&2
ver() { ls "$feed" | sed -n "s/^$1\.\([0-9].*\)\.nupkg$/\1/p" | sort -V | tail -1; }
lc=$(ver 'DotKtX\.AndroidX\.Lifecycle\.ViewModel\.Compose')
[ -n "$lc" ] || { echo "lifecycle-viewmodel-compose is not published in ci-clr-compose-ui-91 yet" >&2; exit 2; }
props="-p:DotKtXLifecycleVersion=$lc"
ss=$(ver 'DotKtX\.AndroidX\.SavedState'); [ -n "$ss" ] && props="$props -p:DotKtXSavedStateVersion=$ss"
rt=$(ver 'DotKtX\.AndroidX\.Compose\.Runtime'); [ -n "$rt" ] && props="$props -p:DotKtXComposeRuntimeVersion=$rt"
echo "$props -p:RestoreAdditionalProjectSources=$PWD/$feed"
