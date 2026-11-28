#!/bin/sh
# Usage: ./ship.sh "message"            -> commit and push
#        ./ship.sh "message" v0.5.0     -> commit, push, and tag a release
set -e
git add -A
git commit -m "${1:-update}"
git push
if [ -n "$2" ]; then
  git tag "$2"
  git push origin "$2"
fi
