#!/usr/bin/env bash
# Kaynağı belirtilen GitHub deposuna gönderir. Termux, Linux, macOS veya Git Bash.
set -euo pipefail

repo="${1:-}"
branch="${2:-main}"
if [[ -z "$repo" ]]; then
  echo "Kullanım: ./kurulum.sh <github-depo-url> [dal]" >&2
  exit 1
fi
cd "$(dirname "$0")"
if [[ ! -d .git ]]; then
  git init -b "$branch"
elif git show-ref --quiet --verify "refs/heads/$branch"; then
  git switch "$branch"
elif [[ "$(git branch --show-current)" != "$branch" ]]; then
  git switch -c "$branch"
fi

if git remote get-url origin >/dev/null 2>&1; then
  [[ "$(git remote get-url origin)" == "$repo" ]] || { echo "origin farklı bir depoya bağlı." >&2; exit 1; }
else
  git remote add origin "$repo"
fi

git add -A
if ! git diff --cached --quiet; then git commit -m "Spattube v0.2.0"; fi
git push -u origin "$branch"
echo "Kaynak gönderildi. Sürüm oluşturmak için Actions altında Spattube release çalıştırılabilir."
