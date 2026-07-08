#!/bin/bash
cd /c/Users/wang/mobile

# Add .gitignore and all source files
git add .gitignore
git add -A

# Commit
git commit -m "feat: init mobile Android project

Co-Authored-By: Claude Fable 5 <noreply@anthropic.com>"

# Push to mobile branch
git push origin master:mobile -f

echo "Done! Pushed to mobile branch"