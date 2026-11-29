#!/bin/sh
# Report checkstyle findings on lines added since the merge base only.
# usage: checkstyle-changed.sh <base-ref> <config.xml>; exit 1 on any error-severity hit.
# Needs CHECKSTYLE_CP (checkstyle + checkstyle-rules); JAVA defaults to java on the PATH.
set -eu
base=$(git merge-base "$1" HEAD); config=$2
# Against the working tree, so uncommitted edits are checked with the line numbers checkstyle sees.
files=$(git diff --name-only --diff-filter=AMR "$base" -- '*.java')
[ -n "$files" ] || exit 0
added=$(mktemp); report=$(mktemp)
# "path:line" for every added line, from the zero-context diff.
# -M over all .java paths so a renamed file counts only its edited lines, not every line.
git diff -U0 -M --no-color "$base" -- '*.java' | awk '
  /^\+\+\+ b\// { f = substr($0, 7) }
  /^@@/ { split($3, a, ","); n = (a[2] == "") ? 1 : a[2]; s = substr(a[1], 2)
          for (i = 0; i < n; i++) print f ":" (s + i) }' > "$added"
"${JAVA:-java}" -Dconfig_loc="$(dirname "$config")" -cp "$CHECKSTYLE_CP" com.puppycrawl.tools.checkstyle.Main \
    -c "$config" $files > "$report" || true
# A config or parse failure must not pass as "no findings".
grep -q "^Audit done" "$report" || { cat "$report" >&2; exit 2; }
# Plain format: "[WARN] /abs/path/File.java:12:0: message [Check]"
root=$(git rev-parse --show-toplevel)/
awk -v root="$root" 'NR == FNR { keep[$0] = 1; next }
  /^\[(WARN|ERROR)\]/ { loc = $2; if (index(loc, root) == 1) loc = substr(loc, length(root) + 1); split(loc, p, ":")
    if ((p[1] ":" p[2]) in keep) { print; if ($1 == "[ERROR]") bad = 1 } }
  END { exit bad }' "$added" "$report"
